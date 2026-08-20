package com.sumedh.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * ShortenRequest — Data Transfer Object (DTO) for incoming requests
 *
 * Concept — DTO (Data Transfer Object):
 *   DTOs are simple classes used to transfer data between layers.
 *   They are NOT stored in the database (unlike Entities).
 *
 *   Why not just use the Entity directly?
 *   1. Security: Don't expose internal fields (like clickCount, id) to clients
 *   2. Validation: DTO has request-specific validation rules
 *   3. Decoupling: API contract is separate from DB structure
 *      (you can change DB without changing API and vice versa)
 *
 * This DTO represents the JSON body of a POST /api/shorten request:
 * {
 *     "originalUrl": "https://www.google.com/very/long/url",
 *     "customAlias": "my-link"   (optional)
 * }
 *
 * Concept — Bean Validation (JSR-380):
 *   Spring validates this object automatically before it reaches our service.
 *   If validation fails, Spring returns 400 Bad Request with error details.
 *   No manual "if (url == null)" checks needed!
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShortenRequest {

    /**
     * The URL the user wants to shorten.
     *
     * @NotBlank    → Cannot be null or empty string or just spaces
     * @Size        → Must be between 5 and 2048 characters
     *                (browsers support URLs up to ~2048 chars)
     *
     * Note: We don't use @URL annotation because it rejects some valid URLs.
     * For production, you'd add a custom validator that checks if URL is reachable.
     */
    @NotBlank(message = "Original URL is required")
    @Size(min = 5, max = 2048, message = "URL must be between 5 and 2048 characters")
    private String originalUrl;

    /**
     * Optional: user can choose their own alias instead of random code.
     * e.g., "my-blog-post" instead of "abc12xyz"
     *
     * @Size  → If provided, must be 3-50 chars
     * @Pattern → Only allow letters, numbers, and hyphens
     *            Regex: ^ = start, [a-zA-Z0-9-]+ = one or more alphanumeric/hyphen, $ = end
     *
     * This field can be null (no annotation for null, just size/pattern if present)
     */
    @Size(min = 3, max = 50, message = "Custom alias must be between 3 and 50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9-]*$",
        message = "Custom alias can only contain letters, numbers, and hyphens"
    )
    private String customAlias;
}
