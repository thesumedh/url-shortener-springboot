package com.sumedh.urlshortener.exception;

/**
 * UrlNotFoundException — Custom Exception for "not found" cases
 *
 * Concept — Custom Exceptions:
 *   Java's built-in exceptions (IllegalArgumentException, RuntimeException, etc.)
 *   are too generic. Custom exceptions make your code more readable:
 *
 *   Bad:  throw new RuntimeException("URL not found");
 *   Good: throw new UrlNotFoundException("abc12xyz");
 *
 *   Custom exceptions also let you:
 *   1. Add custom fields (like shortCode)
 *   2. Handle them specifically in @ExceptionHandler
 *   3. Return proper HTTP status codes (404 vs 400 vs 500)
 *
 * We extend RuntimeException (not Exception) because:
 *   - RuntimeException = "unchecked" → callers don't need try/catch
 *   - Exception = "checked" → every caller must declare throws or try/catch
 *   Spring recommends unchecked exceptions for application-level errors.
 */
public class UrlNotFoundException extends RuntimeException {

    /**
     * The short code that wasn't found.
     * We store it so the exception handler can include it in the error response.
     */
    private final String shortCode;

    /**
     * Constructor — creates the exception with a helpful message.
     *
     * We call super(message) to pass the message to RuntimeException,
     * so it's available via exception.getMessage().
     *
     * @param shortCode the short code that was looked up but not found
     */
    public UrlNotFoundException(String shortCode) {
        // Generate a clear error message with the code that was searched
        super("No URL found for short code: '" + shortCode + "'");
        this.shortCode = shortCode;
    }

    /**
     * Getter for the shortCode field.
     * (We're not using Lombok here because this is a simple exception class)
     *
     * @return the short code that caused this exception
     */
    public String getShortCode() {
        return shortCode;
    }
}
