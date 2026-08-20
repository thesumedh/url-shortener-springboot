package com.sumedh.urlshortener.controller;

import com.sumedh.urlshortener.dto.ShortenRequest;
import com.sumedh.urlshortener.dto.ShortenResponse;
import com.sumedh.urlshortener.service.UrlShortenerService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * UrlShortenerController — The HTTP Layer (REST API)
 *
 * Concept — REST (Representational State Transfer):
 *   REST is an architectural style for building APIs using HTTP.
 *   Key principles:
 *   1. Resources are identified by URLs: /api/urls, /api/urls/{code}
 *   2. Actions are expressed by HTTP methods:
 *      GET    → Read data (idempotent: same result every time)
 *      POST   → Create new data (not idempotent)
 *      PUT    → Update data (idempotent)
 *      DELETE → Delete data (idempotent)
 *   3. Stateless: each request contains all info needed (no sessions)
 *   4. JSON is the standard data format
 *
 * @RestController = @Controller + @ResponseBody
 *   @Controller    → This class handles HTTP requests
 *   @ResponseBody  → Return values are written directly as HTTP response body (JSON)
 *
 * @RequestMapping("/api") → All endpoints in this class start with /api
 *
 * Concept — Controller vs Service:
 *   Controller ONLY handles HTTP concerns:
 *   - Parsing request bodies
 *   - Calling service methods
 *   - Returning proper HTTP status codes
 *   It does NOT contain business logic!
 */
@RestController
@RequestMapping("/api")
public class UrlShortenerController {

    /*
     * Inject the service via constructor injection.
     * The controller delegates ALL business logic to the service.
     */
    private final UrlShortenerService urlShortenerService;

    public UrlShortenerController(UrlShortenerService urlShortenerService) {
        this.urlShortenerService = urlShortenerService;
    }

    // ==========================================
    // ENDPOINT: Create Short URL
    // POST /api/shorten
    // ==========================================

    /**
     * Shorten a long URL.
     *
     * HTTP Method: POST (creating a new resource)
     * URL: http://localhost:8080/api/shorten
     *
     * Request Body (JSON):
     * {
     *     "originalUrl": "https://www.google.com/very/long/search?q=spring+boot",
     *     "customAlias": "my-google"  // optional
     * }
     *
     * Success Response (201 Created):
     * {
     *     "shortUrl": "http://localhost:8080/my-google",
     *     "shortCode": "abc12xyz",
     *     "originalUrl": "https://www.google.com/...",
     *     "clickCount": 0,
     *     "createdAt": "2024-01-15T10:30:00"
     * }
     *
     * @Valid → triggers Bean Validation on the request body.
     *          If @NotBlank fails, Spring throws MethodArgumentNotValidException
     *          which our GlobalExceptionHandler catches.
     *
     * ResponseEntity<ShortenResponse> → allows us to control:
     *   - Response body (the ShortenResponse object)
     *   - HTTP status code (201 Created instead of default 200 OK)
     *   - Response headers (if needed)
     *
     * @param request the validated request DTO
     * @return 201 Created with the shortened URL details
     */
    @PostMapping("/shorten")
    public ResponseEntity<ShortenResponse> shortenUrl(@Valid @RequestBody ShortenRequest request) {
        // Delegate to service — controller doesn't do any logic here
        ShortenResponse response = urlShortenerService.shortenUrl(request);

        // 201 Created is more semantically correct than 200 OK for resource creation
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // ENDPOINT: Get URL Stats
    // GET /api/urls/{shortCode}
    // ==========================================

    /**
     * Get statistics for a specific short URL.
     * Does NOT redirect — returns metadata about the short URL.
     *
     * HTTP Method: GET (reading data, no side effects)
     * URL: http://localhost:8080/api/urls/abc12xyz
     *
     * @PathVariable extracts "abc12xyz" from the URL path.
     *   /api/urls/{shortCode} → @PathVariable String shortCode = "abc12xyz"
     *
     * @param shortCode the short code to look up
     * @return 200 OK with URL stats
     */
    @GetMapping("/urls/{shortCode}")
    public ResponseEntity<ShortenResponse> getUrlStats(@PathVariable String shortCode) {
        ShortenResponse response = urlShortenerService.getUrlStats(shortCode);
        return ResponseEntity.ok(response); // 200 OK
    }

    // ==========================================
    // ENDPOINT: Get All URLs
    // GET /api/urls
    // ==========================================

    /**
     * Get all shortened URLs in the system.
     * Useful for an admin dashboard.
     *
     * HTTP Method: GET
     * URL: http://localhost:8080/api/urls
     *
     * Returns a JSON array of all URL mappings.
     * In production, you'd add authentication + pagination here.
     *
     * @return 200 OK with list of all URLs
     */
    @GetMapping("/urls")
    public ResponseEntity<List<ShortenResponse>> getAllUrls() {
        List<ShortenResponse> urls = urlShortenerService.getAllUrls();
        return ResponseEntity.ok(urls);
    }

    // ==========================================
    // ENDPOINT: Delete a Short URL
    // DELETE /api/urls/{shortCode}
    // ==========================================

    /**
     * Delete a shortened URL.
     *
     * HTTP Method: DELETE (removing a resource)
     * URL: http://localhost:8080/api/urls/abc12xyz
     *
     * Returns 204 No Content — success but nothing to return.
     * This is the standard REST convention for successful DELETE.
     *
     * @param shortCode the code to delete
     * @return 204 No Content
     */
    @DeleteMapping("/urls/{shortCode}")
    public ResponseEntity<Void> deleteUrl(@PathVariable String shortCode) {
        urlShortenerService.deleteUrl(shortCode);
        // 204 No Content = "It worked, but I have nothing to give you back"
        return ResponseEntity.noContent().build();
    }
}
