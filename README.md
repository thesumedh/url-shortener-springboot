# 🔗 URL Shortener — Spring Boot

> Convert long URLs into short, shareable links. Built with Java 17 + Spring Boot 3.  
> **Every single function has a comment explaining what it does and why.**

```
Long URL:  https://www.amazon.in/dp/B09G9HD6PD?ref=ppx_pop_mob_b_asin_title&tag=something
Short URL: http://localhost:8080/abc12xyz
```

**Live endpoints:** `POST /api/shorten` → `GET /{code}` (redirects) → `GET /api/urls/{code}` (stats)

---

## 📋 Table of Contents

- [How It Works (Simple Explanation)](#-how-it-works)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Run on Your Own Device](#-run-on-your-own-device)
- [API Reference](#-api-reference)
- [Test the API](#-test-the-api-with-curl)
- [View the Database (H2 Console)](#-view-the-database)
- [Key Concepts](#-key-concepts-explained)
- [Make It Production Ready](#-make-it-production-ready)

---

## 💡 How It Works

1. **User sends a long URL** via `POST /api/shorten`
2. **We generate a random 8-character code** (e.g., `abc12xyz`) using cryptographically secure random
3. **We store** `{ shortCode: "abc12xyz", originalUrl: "https://..." }` in the database
4. **We return** `http://localhost:8080/abc12xyz` to the user
5. **When someone visits** `http://localhost:8080/abc12xyz`:
   - We look up the code in the database
   - We increment the click counter
   - We send HTTP 302 redirect → browser goes to original URL instantly

---

## 🚀 Tech Stack

| Technology | Version | Why We Use It |
|---|---|---|
| **Java** | 17 (LTS) | Language — widely used in enterprise |
| **Spring Boot** | 3.2 | Framework — handles web server, DB config, DI automatically |
| **Spring Data JPA** | — | Write Java, get SQL for free (no raw SQL needed) |
| **Hibernate** | — | The ORM engine under JPA |
| **H2 Database** | — | In-memory DB for dev — zero installation needed |
| **Lombok** | — | Eliminates boilerplate (`@Data`, `@Builder`, `@NoArgsConstructor`) |
| **Bean Validation** | JSR-380 | Validate inputs with annotations: `@NotBlank`, `@Size` |
| **JUnit 5 + Mockito** | — | Unit tests and mock testing |
| **Maven** | 3.9 | Build tool — downloads dependencies, compiles, packages |

---

## 📁 Project Structure

```
url-shortener-springboot/
├── pom.xml                                        ← Maven config (dependencies, build)
├── src/
│   ├── main/
│   │   ├── java/com/sumedh/urlshortener/
│   │   │   │
│   │   │   ├── UrlShortenerApplication.java       ← Entry point (main method)
│   │   │   │
│   │   │   ├── controller/                        ← HTTP layer (handle requests/responses)
│   │   │   │   ├── UrlShortenerController.java    ← POST /api/shorten, GET /api/urls, DELETE
│   │   │   │   └── RedirectController.java        ← GET /{code} → HTTP 302 redirect
│   │   │   │
│   │   │   ├── service/                           ← Business logic layer
│   │   │   │   └── UrlShortenerService.java       ← Code generation, deduplication, analytics
│   │   │   │
│   │   │   ├── repository/                        ← Database access layer
│   │   │   │   └── UrlMappingRepository.java      ← All DB queries (Spring Data JPA)
│   │   │   │
│   │   │   ├── model/                             ← Database entity
│   │   │   │   └── UrlMapping.java                ← Maps to "url_mappings" table in DB
│   │   │   │
│   │   │   ├── dto/                               ← Data shapes for API
│   │   │   │   ├── ShortenRequest.java            ← JSON input shape + validation rules
│   │   │   │   └── ShortenResponse.java           ← JSON output shape
│   │   │   │
│   │   │   └── exception/                         ← Error handling
│   │   │       ├── UrlNotFoundException.java      ← Thrown when code not found → 404
│   │   │       ├── DuplicateAliasException.java   ← Thrown when alias taken → 409
│   │   │       └── GlobalExceptionHandler.java    ← Catches all exceptions centrally
│   │   │
│   │   └── resources/
│   │       └── application.properties             ← Port, DB URL, JPA settings
│   │
│   └── test/
│       └── java/com/sumedh/urlshortener/
│           ├── service/
│           │   └── UrlShortenerServiceTest.java   ← Unit tests with Mockito
│           └── controller/
│               └── UrlShortenerControllerTest.java ← API tests with MockMvc
│
├── .mvn/wrapper/                                  ← Maven wrapper (no Maven install needed)
├── mvnw                                           ← Run Maven on Mac/Linux: ./mvnw
└── mvnw.cmd                                       ← Run Maven on Windows: mvnw.cmd
```

---

## 🖥️ Run on Your Own Device

### Prerequisites

You only need **Java 17 or higher** installed. That's it.

**Check if you have Java:**
```bash
java --version
# Should show: java 17.x.x or higher
```

**If you don't have Java:**
- Download from: https://adoptium.net/ (free, choose Java 17 LTS)
- Or use IntelliJ IDEA which bundles its own JDK

---

### Step 1 — Clone the repository

```bash
git clone https://github.com/thesumedh/url-shortener-springboot.git
cd url-shortener-springboot
```

---

### Step 2 — Run the app

**Option A: If you have Maven installed**
```bash
mvn spring-boot:run
```

**Option B: Using the Maven Wrapper (no Maven install needed)**
```bash
# On Windows
mvnw.cmd spring-boot:run

# On Mac/Linux
chmod +x mvnw
./mvnw spring-boot:run
```

**Option C: Build a JAR and run it**
```bash
# Build
mvn package -DskipTests

# Run the JAR
java -jar target/url-shortener-1.0.0.jar
```

**Option D: Open in IntelliJ IDEA**
1. File → Open → select the `url-shortener-springboot` folder
2. Wait for Maven to download dependencies (bottom progress bar)
3. Find `UrlShortenerApplication.java` → click the green ▶ button

---

### Step 3 — Verify it's running

Open your browser and go to: **http://localhost:8080/h2-console**

You should see the H2 database console. That means the app is running! ✅

Or run:
```bash
curl http://localhost:8080/api/urls
# Should return: []  (empty list, no URLs yet)
```

---

### Step 4 — Try it!

```bash
# Shorten a URL
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.google.com"}'

# You'll get back something like:
# {
#   "shortUrl": "http://localhost:8080/abc12xyz",
#   "shortCode": "abc12xyz",
#   "originalUrl": "https://www.google.com",
#   "clickCount": 0
# }

# Now visit the short URL in your browser:
# http://localhost:8080/abc12xyz
# → You'll be redirected to Google!
```

> **On Windows without curl?** Use **Postman** (free app) or **Insomnia** to test the API.

---

### Run Tests

```bash
mvn test
```

Tests run automatically. You should see:
```
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 🌐 API Reference

### Base URL
```
http://localhost:8080
```

---

### POST `/api/shorten` — Shorten a URL

**Request:**
```http
POST /api/shorten
Content-Type: application/json

{
    "originalUrl": "https://www.google.com/very/long/url",
    "customAlias": "my-link"
}
```

| Field | Type | Required | Rules |
|---|---|---|---|
| `originalUrl` | String | ✅ Yes | 5–2048 characters |
| `customAlias` | String | ❌ Optional | 3–50 chars, letters/numbers/hyphens only |

**Success Response — 201 Created:**
```json
{
    "shortUrl": "http://localhost:8080/my-link",
    "shortCode": "my-link",
    "originalUrl": "https://www.google.com/very/long/url",
    "clickCount": 0,
    "createdAt": "2024-01-15T10:30:00"
}
```

**Error Responses:**
| Scenario | Status | Body |
|---|---|---|
| Empty URL | 400 | `{"error": "Validation Failed", "fieldErrors": {...}}` |
| Alias already taken | 409 | `{"error": "Alias Already Taken", "message": "..."}` |

---

### GET `/{shortCode}` — Redirect to Original URL

```http
GET /abc12xyz
```

**Response:** HTTP 302 Found — browser follows to original URL automatically.

This also increments the click counter.

---

### GET `/api/urls/{shortCode}` — Get URL Stats

```http
GET /api/urls/abc12xyz
```

**Response — 200 OK:**
```json
{
    "shortUrl": "http://localhost:8080/abc12xyz",
    "shortCode": "abc12xyz",
    "originalUrl": "https://www.google.com",
    "clickCount": 42,
    "createdAt": "2024-01-15T10:30:00"
}
```

---

### GET `/api/urls` — Get All URLs

```http
GET /api/urls
```

**Response — 200 OK:** Array of all shortened URLs.

---

### DELETE `/api/urls/{shortCode}` — Delete a Short URL

```http
DELETE /api/urls/abc12xyz
```

**Response — 204 No Content** (success, nothing returned)

---

## 🧪 Test the API with cURL

Copy-paste these into your terminal:

```bash
# 1. Shorten Google
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.google.com"}'

# 2. Shorten with a custom alias
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.github.com/thesumedh", "customAlias": "my-github"}'

# 3. Test redirect (the -L flag makes curl follow the redirect)
curl -L http://localhost:8080/my-github

# 4. Check click stats after visiting
curl http://localhost:8080/api/urls/my-github

# 5. See all shortened URLs
curl http://localhost:8080/api/urls

# 6. Delete a URL
curl -X DELETE http://localhost:8080/api/urls/my-github

# 7. Try a bad request (should get 400)
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": ""}'
```

---

## 🗄️ View the Database

The H2 web console lets you look at the database like pgAdmin/MySQL Workbench.

1. Make sure the app is running
2. Open: **http://localhost:8080/h2-console**
3. Set:
   - **JDBC URL:** `jdbc:h2:mem:urldb`
   - **User Name:** `sa`
   - **Password:** *(leave empty)*
4. Click **Connect**
5. Run queries in the SQL editor:

```sql
-- See all stored URLs
SELECT * FROM URL_MAPPINGS;

-- Count total URLs
SELECT COUNT(*) FROM URL_MAPPINGS;

-- Find the most clicked
SELECT * FROM URL_MAPPINGS ORDER BY CLICK_COUNT DESC LIMIT 5;
```

> ⚠️ H2 is **in-memory** — all data is wiped when you restart the app. That's intentional for development.

---

## 🔑 Key Concepts Explained

### How URL shortening works
1. User submits long URL
2. We check if we already shortened it (deduplication — no duplicate entries)
3. We generate a random 8-char code: pick 8 characters from `[a-z A-Z 0-9]` using `SecureRandom`
4. `62^8 = ~218 trillion` unique combinations — essentially never runs out
5. If code already exists (extremely rare), we retry with a new random code
6. Store `{ code → originalUrl }` in DB
7. Return `baseUrl/code` to user

### Why HTTP 302 (not 301) for redirects
- **301 Permanent**: Browser caches it forever → never hits our server again → can't count clicks ❌
- **302 Temporary**: Browser always hits our server → we count every click ✅

Real URL shorteners (bit.ly, tinyurl) all use 302.

### Why SecureRandom matters
`java.util.Random` is predictable — if an attacker knows the algorithm and the seed,
they can predict all short codes. `SecureRandom` uses OS-level entropy (unpredictable).
Always use `SecureRandom` for tokens, codes, and anything security-sensitive.

### Why DTOs instead of using Entity directly
The database entity `UrlMapping` has an `id` field — exposing that in API responses leaks internal info.
DTOs (`ShortenRequest`, `ShortenResponse`) let you control exactly what goes in and what comes out.

---

## 🏭 Make It Production Ready

Here's exactly how to take this from a demo to a real production app.

---

### Step 1: Swap H2 for PostgreSQL

**Install PostgreSQL** on your machine or use a cloud instance (Render, Railway, Supabase — all free tier).

**Create a database:**
```sql
CREATE DATABASE urlshortener;
CREATE USER sumedh WITH PASSWORD 'yourpassword';
GRANT ALL PRIVILEGES ON DATABASE urlshortener TO sumedh;
```

**Add PostgreSQL dependency to `pom.xml`:**
```xml
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
```

**Update `application.properties`:**
```properties
# Remove H2 settings, add PostgreSQL
spring.datasource.url=jdbc:postgresql://localhost:5432/urlshortener
spring.datasource.username=sumedh
spring.datasource.password=yourpassword
spring.datasource.driver-class-name=org.postgresql.Driver

# Change this from create-drop to update
spring.jpa.hibernate.ddl-auto=update
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect

# Remove H2 console
# spring.h2.console.enabled=false  (or delete it)
```

That's it. No Java code changes. Restart the app — Hibernate creates the tables in PostgreSQL automatically.

---

### Step 2: Change Your Base URL

In `application.properties`:
```properties
# Development
app.base-url=http://localhost:8080

# Production (your domain)
app.base-url=https://yourdomain.com
```

---

### Step 3: Use Environment Variables for Secrets

Never put passwords in code/properties files. Use environment variables:

```properties
# application.properties
spring.datasource.url=${DATABASE_URL}
spring.datasource.username=${DATABASE_USER}
spring.datasource.password=${DATABASE_PASSWORD}
app.base-url=${BASE_URL:http://localhost:8080}
```

Set them when running:
```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/urlshortener
export DATABASE_USER=sumedh
export DATABASE_PASSWORD=yourpassword
export BASE_URL=https://yourdomain.com

java -jar url-shortener-1.0.0.jar
```

---

### Step 4: Dockerize the Application

**Create `Dockerfile`:**
```dockerfile
# Build stage
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn package -DskipTests

# Runtime stage — smaller image
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/url-shortener-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Build and run:**
```bash
docker build -t url-shortener .
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/urlshortener \
  -e DATABASE_USER=sumedh \
  -e DATABASE_PASSWORD=yourpassword \
  url-shortener
```

---

### Step 5: Add Redis Caching (for high traffic)

Without cache: every redirect hits PostgreSQL (~10ms).
With Redis cache: popular URLs served from memory (~1ms).

**Add dependency:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

**Update `application.properties`:**
```properties
spring.data.redis.host=localhost
spring.data.redis.port=6379
spring.cache.type=redis
```

**Enable caching in your app:**
```java
@SpringBootApplication
@EnableCaching  // add this
public class UrlShortenerApplication { ... }
```

**Add cache to the resolve method in the service:**
```java
@Cacheable(value = "urls", key = "#shortCode")  // cache by shortCode
public String resolveUrl(String shortCode) {
    // This only runs if shortCode is NOT in Redis
    // Redis stores the result for next time
    return repository.findByShortCode(shortCode)
        .orElseThrow(() -> new UrlNotFoundException(shortCode))
        .getOriginalUrl();
}
```

---

### Step 6: Add URL Expiry

Add an `expiresAt` field to `UrlMapping`:
```java
@Column(name = "expires_at")
private LocalDateTime expiresAt; // null = never expires
```

Check expiry in the service:
```java
if (mapping.getExpiresAt() != null && LocalDateTime.now().isAfter(mapping.getExpiresAt())) {
    throw new UrlNotFoundException(shortCode);
}
```

Auto-delete expired entries with a scheduled job:
```java
@Scheduled(cron = "0 0 2 * * *") // runs at 2 AM every day
public void deleteExpiredUrls() {
    repository.deleteByExpiresAtBefore(LocalDateTime.now());
}
```

---

### Step 7: Add Rate Limiting (prevent abuse)

Add **Bucket4j** (popular Spring Boot rate limiting library):
```xml
<dependency>
    <groupId>com.github.vladimir-bukhtoyarov</groupId>
    <artifactId>bucket4j-core</artifactId>
    <version>7.6.0</version>
</dependency>
```

Create a filter that limits to e.g. 10 requests/minute per IP.

---

### Step 8: Add Proper Logging

Replace `System.out.println()` with SLF4J:

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class UrlShortenerService {
    private static final Logger log = LoggerFactory.getLogger(UrlShortenerService.class);

    public ShortenResponse shortenUrl(ShortenRequest request) {
        log.info("Shortening URL: {}", request.getOriginalUrl());
        // ...
        log.info("Created short code: {}", shortCode);
    }
}
```

---

### Step 9: Add Spring Security (Authentication)

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

Secure the management endpoints (GET all, DELETE) but keep redirect public:
```java
@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/{shortCode}").permitAll()        // anyone can use short URLs
                .requestMatchers(HttpMethod.POST, "/api/shorten").permitAll() // anyone can shorten
                .anyRequest().authenticated()                        // everything else needs auth
            )
            .httpBasic()  // or JWT
            .build();
    }
}
```

---

### Step 10: Deploy to Cloud (Free options)

**Option A: Railway (easiest)**
1. Push code to GitHub
2. Create account at railway.app
3. "Deploy from GitHub" → select repo
4. Add PostgreSQL plugin
5. Done — Railway auto-builds and deploys

**Option B: Render**
1. Push to GitHub
2. Create Web Service at render.com
3. Add PostgreSQL database
4. Set environment variables
5. Auto-deploys on every push

**Option C: AWS**
- EC2 for the app
- RDS for PostgreSQL
- ElastiCache for Redis
- ALB for load balancing

---

## 🏁 Production Checklist

- [ ] Swap H2 → PostgreSQL
- [ ] Move secrets to environment variables
- [ ] Change `ddl-auto` from `create-drop` to `validate` or `none`
- [ ] Disable H2 console (`spring.h2.console.enabled=false`)
- [ ] Set `spring.jpa.show-sql=false` (don't print SQL in prod logs)
- [ ] Add logging (SLF4J)
- [ ] Add Redis caching
- [ ] Add rate limiting
- [ ] Dockerize
- [ ] Set up CI/CD (GitHub Actions)
- [ ] Add monitoring (Spring Actuator + Prometheus + Grafana)

---

## 🤝 Contributing

1. Fork the repo
2. Create a feature branch: `git checkout -b feature/url-expiry`
3. Commit your changes: `git commit -m 'add URL expiry feature'`
4. Push: `git push origin feature/url-expiry`
5. Open a Pull Request

---

## 📄 License

MIT — free to use, modify, and distribute.
