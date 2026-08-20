package com.sumedh.urlshortener.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

/**
 * ShortenResponse — Data Transfer Object for outgoing responses
 *
 * This is what our API returns after successfully shortening a URL.
 * We send ONLY the fields the client needs — not internal DB fields.
 *
 * Example JSON response:
 * {
 *     "shortUrl":     "http://localhost:8080/abc12xyz",
 *     "shortCode":    "abc12xyz",
 *     "originalUrl":  "https://google.com/very/long/url",
 *     "clickCount":   0,
 *     "createdAt":    "2024-01-15T10:30:00"
 * }
 *
 * @Builder lets us construct this object cleanly:
 *   ShortenResponse.builder()
 *       .shortUrl("http://...")
 *       .shortCode("abc12xyz")
 *       .build();
 *
 * This is the "Builder Pattern" — avoids telescoping constructors
 * when you have many optional fields.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShortenResponse {

    /**
     * The complete short URL the user can share.
     * e.g., "http://localhost:8080/abc12xyz"
     */
    private String shortUrl;

    /**
     * Just the code part of the URL (without base URL).
     * e.g., "abc12xyz"
     */
    private String shortCode;

    /**
     * The original long URL that was shortened.
     * Useful for the user to confirm we shortened the right URL.
     */
    private String originalUrl;

    /**
     * How many times this short URL has been visited.
     * Starts at 0, increments each time someone uses the short link.
     */
    private Long clickCount;

    /**
     * When this short URL was created.
     * LocalDateTime.toString() produces: "2024-01-15T10:30:00"
     */
    private LocalDateTime createdAt;
}
