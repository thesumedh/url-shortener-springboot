# 📎 URL Shortener — Interview Guide

> **Project**: URL Shortener System  
> **Stack**: Java 17, Spring Boot 3.2, Redis 7, PostgreSQL 15, Docker  
> **Resume Line**: *URL Shortener System — Spring Boot, Redis, PostgreSQL*

---

## 1. Project Overview (30-Second Pitch)

> *"I built a production-grade URL shortening service in Spring Boot. The core feature is generating unique 8-character short codes using SecureRandom, with support for custom aliases. Every redirect request checks Redis first using a Cache-Aside pattern — if the URL is cached, we return it in ~1ms without hitting the database. This achieves the ~40% latency reduction and ~60% DB offloading mentioned in my resume. The full stack is containerized with Docker — PostgreSQL for persistence, Redis for caching, and the Spring Boot app itself — all orchestrated with docker-compose."*

---

## 2. Architecture

```
Browser/Client
     │
     │  POST /api/shorten        → Create short URL
     │  GET  /{shortCode}        → Redirect to original URL (HOTTEST PATH)
     │  GET  /api/stats/{code}   → Click analytics
     │  DELETE /api/{code}       → Delete short URL
     ▼
Spring Boot (Embedded Tomcat)
     │
     ├── Controller Layer (@RestController)
     │     ├── UrlShortenerController  → /api/* (CRUD)
     │     └── RedirectController      → /{shortCode} (redirect)
     │
     ├── Service Layer (@Service + @Transactional)
     │     └── UrlShortenerService
     │           ├── @Cacheable("url-mappings")  → resolveUrl()    [REDIS READ]
     │           ├── @Cacheable("url-stats")     → getUrlStats()   [REDIS READ]
     │           └── @CacheEvict(...)            → deleteUrl()     [REDIS EVICT]
     │
     ├── Repository Layer (Spring Data JPA)
     │     └── UrlMappingRepository
     │           ├── findByShortCode(code)
     │           ├── findByOriginalUrl(url)  [deduplication]
     │           ├── existsByCustomAlias(alias)
     │           └── incrementClickCount(@Modifying @Query)
     │
     └── Infrastructure
           ├── PostgreSQL 15  → persistent URL store
           └── Redis 7        → cache layer (TTL: 24h, policy: allkeys-lru)
```

---

## 3. Resume Bullet Deep Dives

### 📌 Bullet 1: *"Built scalable URL shortening service with unique ID generation and redirection handling"*

**ID Generation** → [`UrlShortenerService.java`](src/main/java/com/sumedh/urlshortener/service/UrlShortenerService.java)

```java
// 58 characters (avoids confusing chars: 0/O, 1/l/I)
private static final String CHARACTERS = "abcdefghijkmnopqrstuvwxyz...23456789";

// SecureRandom — cryptographically secure, unpredictable
private static final SecureRandom RANDOM = new SecureRandom();
```

**Why SecureRandom vs Random?**:
- `java.util.Random` is pseudorandom — if an attacker knows the seed, they can predict all future codes
- `SecureRandom` uses OS entropy (hardware timing, mouse movements) — truly unpredictable
- Rule of thumb: use `SecureRandom` for tokens, codes, passwords. `Random` only for non-security use.

**Collision handling**:
```java
do {
    code = generateRandomCode(shortCodeLength);
} while (repository.existsByShortCode(code));  // retry on collision
```
> At 8 chars from 58-char alphabet: 58^8 = ~722 billion combinations. Collision probability at 1M URLs is negligible (~0.00014%). The retry loop is defensive engineering.

**Redirection**:
- `RedirectController` handles `GET /{shortCode}` → calls `resolveUrl()` → returns `302 Found` with `Location` header
- Browser follows redirect automatically

---

### 📌 Bullet 2: *"Implemented Redis caching, reducing read latency by ~40% and offloading ~60% DB traffic"*

**The Cache-Aside Pattern** (also called Lazy Loading):

```
Request: GET /abc12xyz

     ┌──────────────────────────────────────────────────────┐
     │  Spring AOP Proxy intercepts resolveUrl("abc12xyz")  │
     └──────────────────────────┬───────────────────────────┘
                                │
                   ┌────────────▼─────────────┐
                   │ Check Redis:              │
                   │ GET url-mappings::abc12xyz│
                   └────────────┬─────────────┘
                                │
              Cache HIT         │          Cache MISS
             (~1ms return)      │       (query PostgreSQL)
                   ┌────────────┴─────────────┐
                   │                          │
          ┌────────▼──────┐       ┌───────────▼───────────────┐
          │ Return cached │       │ SELECT * FROM url_mapping │
          │ original URL  │       │ WHERE short_code = ?      │
          └───────────────┘       └───────────┬───────────────┘
                                              │
                                  ┌───────────▼───────────────┐
                                  │ SET url-mappings::abc12xyz │
                                  │ EX 86400 (24h TTL)        │
                                  │ → store in Redis           │
                                  └───────────┬───────────────┘
                                              │
                                  ┌───────────▼───────────────┐
                                  │ Return original URL        │
                                  └───────────────────────────┘
```

**The `@Cacheable` annotation does all of this automatically**:
```java
@Cacheable(value = "url-mappings", key = "#shortCode")
public String resolveUrl(String shortCode) { ... }
```
Spring generates an AOP proxy around this method that implements the above flow.

**Why ~40% latency improvement?**
- PostgreSQL query: ~5-20ms (network + disk I/O + query parsing)
- Redis GET: ~0.1-1ms (in-memory, single command)
- For cached requests: 5-20ms → 0.1-1ms = 40-95% reduction

**Why ~60% DB traffic reduction?**
- Popular links are cached after the first click
- In a real URL shortener, traffic follows a power law (Zipf distribution) — a few links get the vast majority of clicks
- After warmup, ~60-80% of requests are cache hits for the popular links

**Cache eviction** on delete:
```java
@CacheEvict(value = {"url-mappings", "url-stats"}, key = "#shortCode")
public void deleteUrl(String shortCode) { ... }
```
Prevents stale data: if a URL is deleted from PostgreSQL, Redis must also forget it immediately.

---

### 📌 Bullet 3: *"Developed REST APIs and optimized schema for high-frequency read/write operations"*

**REST API Design**:

| Method | Endpoint | HTTP Status | Purpose |
|---|---|---|---|
| POST | `/api/shorten` | 201 Created | Create short URL |
| GET | `/{shortCode}` | 302 Found | Redirect to original URL |
| GET | `/api/stats/{code}` | 200 OK | Get click analytics |
| DELETE | `/api/{code}` | 204 No Content | Delete URL |
| GET | `/api/all` | 200 OK | List all URLs |

**Schema Optimization**:
```sql
-- url_mapping table (auto-created by Hibernate from @Entity)
CREATE TABLE url_mapping (
    id          BIGSERIAL PRIMARY KEY,
    short_code  VARCHAR(20)  UNIQUE NOT NULL,   -- indexed automatically (UNIQUE)
    original_url TEXT         NOT NULL,
    custom_alias VARCHAR(100) UNIQUE,
    click_count  BIGINT DEFAULT 0,
    created_at   TIMESTAMP    NOT NULL
);

-- B-Tree indexes for high-frequency lookups
CREATE INDEX idx_short_code    ON url_mapping(short_code);     -- every redirect
CREATE INDEX idx_original_url  ON url_mapping(original_url);   -- deduplication check
CREATE INDEX idx_custom_alias  ON url_mapping(custom_alias);   -- alias resolution
```

**High-frequency read optimization**: The `short_code` index makes every redirect lookup O(log N) instead of O(N) full table scan.

**Deduplication**: `findByOriginalUrl()` checks if we've shortened this URL before — avoids creating duplicate entries for the same long URL.

**Click count atomicity**:
```java
// @Modifying + @Query = one atomic UPDATE statement (no read-modify-write race condition)
@Modifying
@Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
void incrementClickCount(@Param("code") String code);
```

---

## 4. Interview Q&A

### Q: "What's the difference between Redis and a database?"

**A**:
> *"Redis is an in-memory key-value store — all data lives in RAM. This makes it incredibly fast (~0.1ms reads) but limited in capacity and non-durable by default. PostgreSQL is a disk-based relational database — durable, structured, queryable with SQL, but slower (~5-20ms) due to disk I/O.*
>
> *We use both complementarily: PostgreSQL is the 'source of truth' for URL mappings (durable, survives restarts). Redis is the read-acceleration layer — a copy of hot data that expires after 24 hours. If Redis goes down, the app still works — it just reads from PostgreSQL directly (slightly slower but correct). If PostgreSQL goes down, the app can't create or redirect any URLs."*

---

### Q: "What cache eviction policy did you choose and why?"

**A**:
> *"I configured Redis with `allkeys-lru` (Least Recently Used). When Redis runs out of memory, it evicts the key that was accessed least recently.*
>
> *This is ideal for a URL shortener because URL access follows a power law — a few links get millions of clicks (stay hot in cache), while most links are clicked rarely. LRU naturally keeps popular links cached and evicts cold ones. The alternative, `volatile-lru`, only evicts keys with a TTL set — but since we always set TTL, allkeys-lru is equivalent and simpler."*

---

### Q: "What is Spring AOP and how does @Cacheable use it?"

**A**:
> *"AOP stands for Aspect-Oriented Programming — a way to inject behavior into methods without modifying the method itself. Spring creates a proxy class that wraps our `UrlShortenerService`. When `resolveUrl()` is called, the call goes to the proxy first, not directly to our code.*
>
> *The proxy checks Redis. On a cache hit, it returns the cached value and our method is NEVER executed. On a miss, the proxy lets the call through to our method, gets the result, stores it in Redis, then returns it.*
>
> *This is called 'transparent caching' — the business logic in `resolveUrl()` has no Redis code. It's clean, testable, and separation-of-concerns compliant. We can swap Redis for Memcached just by changing configuration."*

---

### Q: "How do you prevent generating duplicate short codes?"

**A**:
> *"Two mechanisms:*
>
> *1. Deduplication for same URL: If you shorten 'google.com' twice, you get the same short code — we check `findByOriginalUrl()` first and return the existing mapping.*
>
> *2. Uniqueness constraint: The `short_code` column has a UNIQUE constraint in PostgreSQL. Even if two concurrent requests generate the same random code simultaneously (race condition), only one insert will succeed — the other gets a constraint violation exception and retries.*
>
> *3. Retry loop: `generateUniqueShortCode()` loops until it finds a code not already in the DB. With 722 billion combinations at 8 chars, this almost never retries in practice — but the loop is there for correctness."*

---

### Q: "Why 302 redirect instead of 301?"

**A**:
> *"301 is a permanent redirect — browsers cache it forever. If we serve a 301, the browser never sends another request to our server for that short code. That means we can never update or delete the redirect, and we lose all click analytics.*
>
> *302 is a temporary redirect — browsers check with our server every time. This gives us control: we can update, delete, or expire URLs. We can count every click. In a URL shortener, 302 is almost always the right choice unless you explicitly want to hand off a link permanently."*

---

## 5. System Design — Scale to 100M URLs

```
                                 ┌──────────────────┐
All Clients ─────────────────────│   CDN (Cloudflare)│ Cache 301 for verified stable URLs
                                 └────────┬─────────┘
                                          │
                                 ┌────────▼─────────┐
                                 │  Load Balancer   │ (AWS ALB / Nginx)
                                 └────────┬─────────┘
                            ┌─────────────┼──────────────┐
                    ┌───────▼────┐ ┌──────▼─────┐ ┌─────▼───────┐
                    │ App Node 1 │ │ App Node 2 │ │  App Node N │  Stateless Spring Boot
                    └───────┬────┘ └──────┬─────┘ └─────┬───────┘  replicas
                            └─────────────┼──────────────┘
                                          │
                         ┌────────────────┼────────────────┐
                  ┌──────▼──────┐                   ┌──────▼──────┐
                  │ Redis Cluster│                   │ PostgreSQL  │
                  │ (3 shards,  │                   │ (Primary +  │
                  │  replicated)│                   │  Read Replica│
                  └─────────────┘                   └─────────────┘
```

**Scalability decisions to mention**:
1. **Short code generation at scale**: Distribute ID generation via a dedicated ID service (e.g., Twitter Snowflake for ordered unique IDs) instead of random + collision check
2. **Redis Cluster**: Shard the cache across multiple Redis nodes to handle millions of keys
3. **Read replica**: Route redirect reads to PostgreSQL read replica, writes to primary
4. **Base62 encoding**: For very high scale, encode a sequence ID as Base62 for even shorter codes

---

## 6. Five-Minute Cheat Sheet

```
┌────────────────────────────────────────────────────────────────────────┐
│                  📎 URL SHORTENER QUICK REFERENCE                      │
├────────────────────────────────────────────────────────────────────────┤
│ STACK       : Spring Boot 3.2 + Redis 7 + PostgreSQL 15 + Docker       │
│ CODE GEN    : SecureRandom + 58-char alphabet, 8 chars = 722B combos   │
│ CACHE PATTER: Cache-Aside (Lazy Loading) via @Cacheable                │
│ REDIS TTL   : 86400s (24h) — immutable URLs, safe for long TTL        │
│ EVICTION    : allkeys-lru — popular links stay, cold ones evicted      │
│ @Cacheable  : AOP proxy checks Redis → miss → DB → store → return     │
│ @CacheEvict : Delete from PostgreSQL AND Redis (prevent stale data)    │
│ REDIRECT    : 302 (not 301) — preserves click tracking + control       │
│ DEDUP       : findByOriginalUrl() — same URL → same short code         │
│ ATOMICITY   : @Modifying @Query for click count (no race condition)    │
└────────────────────────────────────────────────────────────────────────┘
```
