# 🔗 URL Shortener — Spring Boot

A clean, production-ready URL Shortener REST API built with **Java 17 + Spring Boot 3**.  
Every function is thoroughly commented to explain the concept behind it.

---

## 🏗️ Project Architecture

```
URL Shortener
├── Controller Layer    → Handles HTTP (REST endpoints)
├── Service Layer       → Business logic (URL generation, validation)
├── Repository Layer    → Database access (JPA/Hibernate)
└── Model / DTO         → Data structures (Entity + DTOs)
```

**Layered Architecture = Separation of Concerns**
- Each layer has ONE job
- Easy to test (mock lower layers)
- Easy to swap (e.g., change DB without touching API)

---

## 🚀 Tech Stack

| Technology | Purpose |
|---|---|
| Java 17 | Language |
| Spring Boot 3.2 | Framework (IoC, auto-config) |
| Spring Data JPA | Database ORM (Hibernate under the hood) |
| H2 In-Memory DB | Database (no setup needed!) |
| Lombok | Boilerplate reduction (@Data, @Builder) |
| Bean Validation | Input validation (@NotBlank, @Size) |
| JUnit 5 + Mockito | Unit & integration testing |

---

## 📁 Project Structure

```
src/
├── main/
│   ├── java/com/sumedh/urlshortener/
│   │   ├── UrlShortenerApplication.java     # Spring Boot entry point
│   │   ├── controller/
│   │   │   ├── UrlShortenerController.java  # REST API endpoints
│   │   │   └── RedirectController.java      # Handles /{code} → redirect
│   │   ├── service/
│   │   │   └── UrlShortenerService.java     # All business logic here
│   │   ├── repository/
│   │   │   └── UrlMappingRepository.java    # JPA repository (DB access)
│   │   ├── model/
│   │   │   └── UrlMapping.java              # JPA Entity (DB table)
│   │   ├── dto/
│   │   │   ├── ShortenRequest.java          # Request body DTO
│   │   │   └── ShortenResponse.java         # Response body DTO
│   │   └── exception/
│   │       ├── UrlNotFoundException.java    # Custom 404 exception
│   │       ├── DuplicateAliasException.java # Custom 409 exception
│   │       └── GlobalExceptionHandler.java  # Centralized error handling
│   └── resources/
│       └── application.properties           # App configuration
└── test/
    └── java/com/sumedh/urlshortener/
        ├── service/UrlShortenerServiceTest.java     # Unit tests (Mockito)
        └── controller/UrlShortenerControllerTest.java # Slice tests (MockMvc)
```

---

## 🏃 How to Run

### Prerequisites
- Java 17+
- Maven 3.8+

### Run the app
```bash
# In the project root (where pom.xml is)
mvn spring-boot:run
```

The app starts at **http://localhost:8080**

### Run tests
```bash
mvn test
```

---

## 🌐 API Endpoints

### 1. Shorten a URL
```
POST /api/shorten
Content-Type: application/json

{
    "originalUrl": "https://www.google.com/very/long/url/here",
    "customAlias": "my-google"  // optional
}
```

**Response (201 Created):**
```json
{
    "shortUrl": "http://localhost:8080/my-google",
    "shortCode": "my-google",
    "originalUrl": "https://www.google.com/very/long/url/here",
    "clickCount": 0,
    "createdAt": "2024-01-15T10:30:00"
}
```

---

### 2. Use the Short URL (Redirect)
```
GET http://localhost:8080/{shortCode}
```
→ Browser is redirected to the original URL (HTTP 302)

---

### 3. Get URL Stats
```
GET /api/urls/{shortCode}
```

**Response (200 OK):**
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

### 4. Get All URLs
```
GET /api/urls
```

---

### 5. Delete a Short URL
```
DELETE /api/urls/{shortCode}
```
**Response: 204 No Content**

---

## 🗄️ Database Console (H2)

Visit **http://localhost:8080/h2-console**
- JDBC URL: `jdbc:h2:mem:urldb`
- Username: `sa`
- Password: *(empty)*

You can run SQL queries directly here!

---

## 🔑 Key Concepts Implemented

### 1. URL Shortening Algorithm
- Generate an 8-character alphanumeric code using `SecureRandom`
- Check DB for collision → retry if taken
- 62^8 = ~218 trillion unique combinations

### 2. HTTP Redirects (302 vs 301)
- **302 (Temporary)**: Browser doesn't cache → every click hits our server → we can count clicks ✓
- **301 (Permanent)**: Browser caches → faster, but can't count clicks ✗

### 3. Transactional (@Transactional)
- Wraps DB operations in a transaction
- If anything fails → database is rolled back (no partial writes)

### 4. Custom Exception Handling
- `UrlNotFoundException` → 404 Not Found
- `DuplicateAliasException` → 409 Conflict
- `GlobalExceptionHandler` → Centralizes all error responses

### 5. DTO Pattern
- Separates API contract from DB structure
- `ShortenRequest` validates incoming data
- `ShortenResponse` controls what we expose to clients

---

## 🧪 cURL Examples

```bash
# Shorten a URL
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.google.com"}'

# Shorten with custom alias
curl -X POST http://localhost:8080/api/shorten \
  -H "Content-Type: application/json" \
  -d '{"originalUrl": "https://www.github.com", "customAlias": "my-github"}'

# Get stats
curl http://localhost:8080/api/urls/abc12xyz

# Delete
curl -X DELETE http://localhost:8080/api/urls/abc12xyz

# Test redirect (follow the redirect)
curl -L http://localhost:8080/abc12xyz
```

---

## 💡 Interview Discussion Points

- **Why Spring Boot?** Opinionated, convention over configuration, embedded server, production-ready
- **Why JPA/Hibernate?** Avoids boilerplate SQL, database-agnostic, easy CRUD
- **Why H2?** Zero setup for development; swap to PostgreSQL by changing one property
- **Why SecureRandom?** `java.util.Random` is predictable; security matters even in small services
- **Scaling considerations**: Add Redis cache for hot URLs, use PostgreSQL, add rate limiting
- **What would you add in prod?** Authentication, rate limiting, URL expiry, analytics dashboard
