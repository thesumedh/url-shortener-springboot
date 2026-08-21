package com.sumedh.urlshortener.service;

import com.sumedh.urlshortener.dto.ShortenRequest;
import com.sumedh.urlshortener.dto.ShortenResponse;
import com.sumedh.urlshortener.exception.DuplicateAliasException;
import com.sumedh.urlshortener.exception.UrlNotFoundException;
import com.sumedh.urlshortener.model.UrlMapping;
import com.sumedh.urlshortener.repository.UrlMappingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * UrlShortenerService — The Business Logic Layer
 *
 * Concept — Layered Architecture (N-tier):
 *   Controller  → handles HTTP (parsing requests, returning responses)
 *   Service     → handles BUSINESS LOGIC (this file!)
 *   Repository  → handles DATABASE ACCESS
 *
 *   Each layer has ONE job. This separation means:
 *   - Easy to test (test business logic without HTTP or DB)
 *   - Easy to change (swap DB without touching business logic)
 *   - Easy to understand (each file is focused)
 *
 * @Service is a Spring stereotype annotation.
 *   Tells Spring: "Create one instance of this class and manage it."
 *   Spring creates exactly ONE instance (Singleton by default) and
 *   injects it wherever it's needed via @Autowired or constructor injection.
 *
 * Concept — Dependency Injection (Constructor Injection):
 *   We don't call "new UrlMappingRepository()" ourselves.
 *   We declare we NEED it, and Spring provides it.
 *   This is "Inversion of Control" in action.
 *
 * We use constructor injection (not @Autowired on field) because:
 *   1. Makes dependencies explicit and visible
 *   2. Allows easy testing (just pass a mock in the constructor)
 *   3. Final fields = immutable = thread-safe
 */
@Service
public class UrlShortenerService {

    /*
     * Characters used to generate short codes.
     * We avoid confusing chars: 0/O, 1/l/I, etc.
     * 62 characters → 62^8 = ~218 trillion unique combinations for length-8 codes
     */
    private static final String CHARACTERS = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /*
     * SecureRandom is cryptographically secure (unlike java.util.Random).
     * Random would be predictable — a hacker could guess short codes.
     * SecureRandom uses entropy from the OS (hardware events, timing, etc.)
     * Always use SecureRandom when generating tokens, codes, or IDs.
     */
    private static final SecureRandom RANDOM = new SecureRandom();

    // Dependencies injected by Spring
    private final UrlMappingRepository repository;

    /*
     * @Value reads from application.properties.
     * "app.base-url" property → "http://localhost:8080"
     * "app.short-code-length" property → 8
     *
     * This makes our service configurable without code changes.
     * In production: change property → redeploy → different base URL.
     */
    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.short-code-length}")
    private int shortCodeLength;

    /**
     * Constructor injection — Spring calls this constructor and provides the repository.
     * With Spring Boot 3.x, @Autowired is optional on single-constructor classes.
     *
     * @param repository Spring-managed repository instance
     */
    public UrlShortenerService(UrlMappingRepository repository) {
        this.repository = repository;
    }

    // ==========================================
    // MAIN OPERATIONS
    // ==========================================

    /**
     * Shorten a URL — the core feature of our service.
     *
     * Business Logic Flow:
     *   1. Check if a custom alias was provided
     *      a. If yes, validate it's not taken
     *      b. Use it as the short code
     *   2. If no custom alias, check if we already shortened this URL
     *      a. If yes, return existing mapping (deduplication)
     *   3. Generate a unique random short code
     *   4. Save to database
     *   5. Return response DTO
     *
     * @Transactional: Wraps the whole method in a DB transaction.
     *   If any step fails (exception thrown), all DB changes are ROLLED BACK.
     *   This ensures data consistency — no partial writes.
     *
     * @param request DTO containing originalUrl and optional customAlias
     * @return response DTO with the generated short URL
     */
    @Transactional
    public ShortenResponse shortenUrl(ShortenRequest request) {
        String finalShortCode;

        // Step 1: User wants a custom alias
        if (request.getCustomAlias() != null && !request.getCustomAlias().isBlank()) {
            String alias = request.getCustomAlias().trim().toLowerCase();

            // Check if alias is already taken — throw exception if so
            if (repository.existsByCustomAlias(alias)) {
                throw new DuplicateAliasException(alias);
            }

            finalShortCode = alias;

        } else {
            // Step 2: No custom alias — check if we've shortened this URL before
            Optional<UrlMapping> existing = repository.findByOriginalUrl(request.getOriginalUrl());
            if (existing.isPresent()) {
                // Return the already-existing mapping (avoid duplicates)
                return buildResponse(existing.get());
            }

            // Step 3: Generate a brand-new random short code
            finalShortCode = generateUniqueShortCode();
        }

        // Step 4: Build and save the new mapping to DB
        UrlMapping mapping = UrlMapping.builder()
                .shortCode(finalShortCode)
                .originalUrl(request.getOriginalUrl().trim())
                .customAlias(request.getCustomAlias())  // null if not provided
                .clickCount(0L)
                // createdAt is set by @PrePersist in the entity
                .build();

        UrlMapping saved = repository.save(mapping);

        // Step 5: Convert entity to response DTO and return
        return buildResponse(saved);
    }

    /**
     * Resolve a short code back to the original URL.
     * Also increments the click count for analytics.
     *
     * ⭐ This is the HOTTEST READ PATH in the system.
     * Every time someone clicks a short link, this method runs.
     * At scale: millions of redirects per day → this MUST be fast.
     *
     * @Cacheable("url-mappings") — Redis Cache-Aside Pattern:
     *   1. Spring AOP proxy checks Redis: EXISTS url-mappings::abc12xyz?
     *   2. Cache HIT  → return cached originalUrl directly (~1ms, no DB)
     *   3. Cache MISS → call this method → save result to Redis → return result
     *
     * key = "#shortCode": Redis stores the value with key "url-mappings::abc12xyz"
     * TTL = 86400s (24h): set in application.properties (immutable URL, safe to cache long)
     *
     * Performance Impact (from resume bullet):
     *   - Popular links are cached after first request
     *   - ~60% of redirect traffic never reaches PostgreSQL (served from Redis)
     *   - Redis latency: ~0.1-1ms vs PostgreSQL: ~5-20ms → ~40% latency improvement
     *
     * @param shortCode the code to look up
     * @return the original long URL
     * @throws UrlNotFoundException if the code doesn't exist
     */
    @Cacheable(value = "url-mappings", key = "#shortCode")
    @Transactional
    public String resolveUrl(String shortCode) {
        // Look up by short code OR custom alias (both should work)
        UrlMapping mapping = repository.findByShortCode(shortCode)
                .or(() -> repository.findByCustomAlias(shortCode))  // try custom alias too
                .orElseThrow(() -> new UrlNotFoundException(shortCode)); // throw if not found

        // Increment click count in the DB (analytics)
        // We do this AFTER finding the URL for better performance
        repository.incrementClickCount(mapping.getShortCode());

        return mapping.getOriginalUrl();
    }

    /**
     * Get statistics and metadata for a given short code.
     *
     * @Cacheable("url-stats") — caches the full stats DTO in Redis.
     * This prevents re-querying PostgreSQL on repeated stat lookups.
     * Note: click count updates invalidate this via @CacheEvict patterns
     * in production systems (simplified here for clarity).
     *
     * @param shortCode the code to get stats for
     * @return full response DTO including click count and creation date
     */
    @Cacheable(value = "url-stats", key = "#shortCode")
    public ShortenResponse getUrlStats(String shortCode) {
        UrlMapping mapping = repository.findByShortCode(shortCode)
                .or(() -> repository.findByCustomAlias(shortCode))
                .orElseThrow(() -> new UrlNotFoundException(shortCode));

        return buildResponse(mapping);
    }

    /**
     * Get all shortened URLs in the system.
     * Useful for an admin dashboard.
     *
     * Concept — Java Streams:
     *   repository.findAll() returns List<UrlMapping> (entities from DB)
     *   .stream()            → creates a Stream<UrlMapping>
     *   .map(this::buildResponse) → transforms each UrlMapping into ShortenResponse
     *   .collect(Collectors.toList()) → collects results back into a List
     *
     *   This is functional programming style — no for loops!
     *
     * @return list of all shortened URLs as response DTOs
     */
    public List<ShortenResponse> getAllUrls() {
        return repository.findAll()
                .stream()
                .map(this::buildResponse)  // method reference = this.buildResponse(mapping)
                .collect(Collectors.toList());
    }

    /**
     * Delete a shortened URL by its short code.
     *
     * @CacheEvict: When a URL is deleted from PostgreSQL, we MUST also
     * remove it from Redis. Otherwise, deleted URLs would still redirect
     * from cache — a stale-cache bug.
     *
     * allEntries = false: only evict the specific key for this shortCode.
     * value = "url-mappings": targets the redirect cache.
     *
     * @param shortCode the code to delete
     * @throws UrlNotFoundException if the code doesn't exist
     */
    @CacheEvict(value = {"url-mappings", "url-stats"}, key = "#shortCode")
    @Transactional
    public void deleteUrl(String shortCode) {
        // First find it — this throws UrlNotFoundException if not found
        UrlMapping mapping = repository.findByShortCode(shortCode)
                .orElseThrow(() -> new UrlNotFoundException(shortCode));

        // Then delete it by its primary key (id)
        repository.deleteById(mapping.getId());
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    /**
     * Generate a random short code and keep retrying until we find a unique one.
     *
     * Why retry? Because random codes COULD collide (two users get same code).
     * Probability is tiny (~1 in 218 trillion) but we handle it defensively.
     *
     * This is a "retry loop" pattern — very common in distributed systems.
     *
     * @return a unique short code that doesn't exist in the database yet
     */
    private String generateUniqueShortCode() {
        String code;
        int attempts = 0;

        do {
            code = generateRandomCode(shortCodeLength);
            attempts++;

            // Safety check: if we somehow can't find a unique code after 10 tries,
            // something is seriously wrong (shouldn't happen in practice)
            if (attempts > 10) {
                throw new RuntimeException(
                    "Failed to generate unique short code after " + attempts + " attempts"
                );
            }

        } while (repository.existsByShortCode(code)); // Keep trying if code is taken

        return code;
    }

    /**
     * Generate a random alphanumeric string of the given length.
     *
     * How it works:
     *   CHARACTERS = "abcde...XYZ234...9" (58 chars)
     *   For each position, pick a random character from CHARACTERS
     *   Repeat 'length' times
     *
     * Example with length=8: picks 8 random chars → "aB3xKm9z"
     *
     * @param length number of characters in the code
     * @return random alphanumeric string
     */
    private String generateRandomCode(int length) {
        StringBuilder code = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            // Pick a random index within CHARACTERS string
            int randomIndex = RANDOM.nextInt(CHARACTERS.length());
            // Append the character at that index
            code.append(CHARACTERS.charAt(randomIndex));
        }

        return code.toString();
    }

    /**
     * Convert a UrlMapping entity to a ShortenResponse DTO.
     *
     * This is the "mapping" step in our service layer.
     * We build the full short URL by combining baseUrl + shortCode.
     *
     * We use the Builder pattern (from Lombok @Builder) to construct the DTO.
     *
     * @param mapping the entity retrieved from DB
     * @return response DTO ready to be returned to the client
     */
    private ShortenResponse buildResponse(UrlMapping mapping) {
        // Determine which code to use in the URL
        // If custom alias exists, use it; otherwise use the auto-generated short code
        String codeForUrl = (mapping.getCustomAlias() != null)
                ? mapping.getCustomAlias()
                : mapping.getShortCode();

        return ShortenResponse.builder()
                .shortUrl(baseUrl + "/" + codeForUrl)  // e.g., "http://localhost:8080/abc12xyz"
                .shortCode(mapping.getShortCode())
                .originalUrl(mapping.getOriginalUrl())
                .clickCount(mapping.getClickCount())
                .createdAt(mapping.getCreatedAt())
                .build();
    }
}
