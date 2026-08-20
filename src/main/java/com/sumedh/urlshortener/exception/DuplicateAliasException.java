package com.sumedh.urlshortener.exception;

/**
 * DuplicateAliasException — Thrown when user wants a custom alias that's already taken
 *
 * Example scenario:
 *   User A: POST /api/shorten { customAlias: "my-blog" }  → Success ✓
 *   User B: POST /api/shorten { customAlias: "my-blog" }  → Throws this exception ✗
 *
 * The GlobalExceptionHandler catches this and returns HTTP 409 Conflict.
 */
public class DuplicateAliasException extends RuntimeException {

    /** The alias that was already taken */
    private final String alias;

    /**
     * Creates the exception with the conflicting alias.
     *
     * @param alias the custom alias that's already in use
     */
    public DuplicateAliasException(String alias) {
        super("Custom alias '" + alias + "' is already taken. Please choose a different one.");
        this.alias = alias;
    }

    /**
     * @return the alias that caused this conflict
     */
    public String getAlias() {
        return alias;
    }
}
