package com.sumedh.urlshortener.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * UrlMapping — The Entity/Model class
 *
 * An "Entity" in Spring/JPA represents a database table.
 * Each instance of this class = one row in the "url_mappings" table.
 *
 * Concept — ORM (Object-Relational Mapping):
 *   Instead of writing SQL like "CREATE TABLE url_mappings (...)",
 *   we just write a Java class with annotations.
 *   Hibernate reads these annotations and auto-creates the table for us.
 *
 * Example mapping:
 *   Java Class Field  →  Database Column
 *   id                →  id (BIGINT PRIMARY KEY AUTO_INCREMENT)
 *   shortCode         →  short_code (VARCHAR UNIQUE NOT NULL)
 *   originalUrl       →  original_url (VARCHAR NOT NULL)
 *   clickCount        →  click_count (BIGINT)
 *   createdAt         →  created_at (TIMESTAMP)
 *
 * Lombok Annotations:
 *   @Data             → generates getters, setters, equals(), hashCode(), toString()
 *   @NoArgsConstructor → generates: public UrlMapping() {}
 *   @AllArgsConstructor → generates constructor with all fields
 *   @Builder          → lets you use: UrlMapping.builder().shortCode("abc").build()
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity // Marks this class as a JPA entity (database table)
@Table(name = "url_mappings") // Name of the table in DB (optional, defaults to class name)
public class UrlMapping {

    /**
     * Primary key — every database table needs a unique identifier for each row.
     *
     * @Id         → This field is the primary key
     * @GeneratedValue → DB auto-generates this value (auto-increment)
     * GenerationType.IDENTITY → Uses DB's native auto-increment (best for H2/PostgreSQL/MySQL)
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The short code — the random string that replaces the long URL.
     * e.g., in "http://localhost:8080/abc12xyz", the short code is "abc12xyz"
     *
     * @Column(unique=true) → Database enforces no duplicate short codes
     * @Column(nullable=false) → Database rejects null values
     */
    @Column(name = "short_code", unique = true, nullable = false, length = 20)
    private String shortCode;

    /**
     * The original long URL that the user wants to shorten.
     * e.g., "https://www.google.com/search?q=spring+boot+tutorial&hl=en"
     *
     * columnDefinition="TEXT" → Stores unlimited length text (URLs can be very long)
     */
    @NotBlank(message = "Original URL cannot be blank") // Validation: fail before hitting DB
    @Column(name = "original_url", nullable = false, columnDefinition = "TEXT")
    private String originalUrl;

    /**
     * How many times this short URL has been clicked/used.
     * Useful for analytics — "How popular is this link?"
     */
    @Builder.Default // Lombok: when using @Builder, use this default value
    @Column(name = "click_count")
    private Long clickCount = 0L;

    /**
     * When was this short URL created?
     * LocalDateTime = date + time without timezone (like "2024-01-15 10:30:00")
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /**
     * Optional: custom alias the user provides.
     * e.g., instead of random "abc12xyz", use "my-blog-post"
     * null if user didn't provide one.
     */
    @Column(name = "custom_alias", unique = true, length = 50)
    private String customAlias;

    /**
     * @PrePersist — a JPA lifecycle callback.
     * This method is automatically called BEFORE the entity is saved to DB for the first time.
     * We use it to auto-set the creation timestamp so we don't have to set it manually.
     */
    @PrePersist
    protected void onCreate() {
        // Auto-fill createdAt with current time when saving for the first time
        this.createdAt = LocalDateTime.now();
    }
}
