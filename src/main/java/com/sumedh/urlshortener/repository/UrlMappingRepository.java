package com.sumedh.urlshortener.repository;

import com.sumedh.urlshortener.model.UrlMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * UrlMappingRepository — The Data Access Layer (DAL)
 *
 * Concept — Repository Pattern:
 *   Instead of writing raw SQL/JDBC code scattered across the app,
 *   we centralize all database operations in one place: the repository.
 *   This makes the code cleaner, testable, and follows separation of concerns.
 *
 * Concept — JpaRepository<T, ID>:
 *   By extending JpaRepository, we get 20+ database methods for FREE:
 *
 *   From CrudRepository:
 *     save(entity)         → INSERT or UPDATE
 *     findById(id)         → SELECT * WHERE id=?   returns Optional<T>
 *     findAll()            → SELECT * FROM table
 *     deleteById(id)       → DELETE WHERE id=?
 *     count()              → SELECT COUNT(*)
 *     existsById(id)       → SELECT EXISTS(...)
 *
 *   From JpaRepository (adds):
 *     findAll(Sort)        → SELECT with ORDER BY
 *     findAll(Pageable)    → SELECT with LIMIT/OFFSET (pagination)
 *     saveAll(entities)    → batch INSERT
 *     flush()              → force write to DB
 *
 *   Type parameters:
 *     T  = UrlMapping (the entity type this repo manages)
 *     ID = Long (type of the primary key)
 *
 * Concept — Optional<T>:
 *   Java 8+ way to handle nullable return values safely.
 *   Instead of returning null (which causes NullPointerExceptions),
 *   we return Optional.empty() or Optional.of(value).
 *   Forces callers to think about the "not found" case.
 */
@Repository // Marks this as a Spring-managed repository bean (also enables exception translation)
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {

    /**
     * Find a URL mapping by its short code.
     *
     * Spring Data JPA "query derivation" — no SQL needed!
     * Spring reads the method name and auto-generates:
     *   SELECT * FROM url_mappings WHERE short_code = ?
     *
     * Naming convention: findBy[FieldName]
     *   findByShortCode  → WHERE short_code = ?
     *   findByOriginalUrl → WHERE original_url = ?
     *   findByShortCodeAndOriginalUrl → WHERE short_code=? AND original_url=?
     *
     * @param shortCode the 8-char code (e.g., "abc12xyz")
     * @return Optional containing the mapping if found, empty Optional if not
     */
    Optional<UrlMapping> findByShortCode(String shortCode);

    /**
     * Find a URL mapping by its optional custom alias.
     * e.g., user chose "my-blog" as alias instead of random code
     *
     * Auto-generated SQL:
     *   SELECT * FROM url_mappings WHERE custom_alias = ?
     *
     * @param customAlias the user-chosen alias
     * @return Optional containing the mapping if found
     */
    Optional<UrlMapping> findByCustomAlias(String customAlias);

    /**
     * Check if a short code already exists in the database.
     * Used to ensure uniqueness before saving.
     *
     * Auto-generated SQL:
     *   SELECT COUNT(*) > 0 FROM url_mappings WHERE short_code = ?
     *
     * @param shortCode the code to check
     * @return true if it already exists, false otherwise
     */
    boolean existsByShortCode(String shortCode);

    /**
     * Check if a custom alias already exists.
     * Prevents two users from claiming the same alias.
     *
     * @param customAlias the alias to check
     * @return true if taken, false if available
     */
    boolean existsByCustomAlias(String customAlias);

    /**
     * Find mapping by original URL — useful to avoid duplicate entries.
     * If someone tries to shorten the same URL twice, we can return the existing one.
     *
     * @param originalUrl the full URL
     * @return Optional with existing mapping if found
     */
    Optional<UrlMapping> findByOriginalUrl(String originalUrl);

    /**
     * Increment the click counter for a given short code.
     *
     * @Modifying + @Transactional: Required for UPDATE/DELETE queries.
     *   - @Modifying tells Spring Data this is not a SELECT query
     *   - @Transactional ensures the operation is atomic (all-or-nothing)
     *
     * @Query: Custom JPQL (Java Persistence Query Language).
     *   JPQL uses entity/field names, NOT table/column names.
     *   "UrlMapping u" refers to the class, "u.clickCount" to the field.
     *
     * This is more efficient than: fetch → increment in Java → save
     * Because it executes a single SQL UPDATE instead of SELECT + UPDATE.
     *
     * @param shortCode the short code whose count to increment
     */
    @Modifying
    @Transactional
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :shortCode")
    void incrementClickCount(@Param("shortCode") String shortCode);
}
