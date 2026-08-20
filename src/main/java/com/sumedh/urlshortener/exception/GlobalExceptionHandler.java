package com.sumedh.urlshortener.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GlobalExceptionHandler — Centralized Error Handling
 *
 * Concept — @RestControllerAdvice (AOP - Aspect Oriented Programming):
 *   Without this, every controller would need try/catch blocks everywhere.
 *   With this, exceptions "bubble up" and are caught here centrally.
 *
 *   @RestControllerAdvice = @ControllerAdvice + @ResponseBody
 *   It intercepts exceptions from ALL controllers in the application.
 *
 *   This is the "Don't Repeat Yourself" (DRY) principle applied to error handling.
 *
 * HTTP Status Codes (important for interviews!):
 *   200 OK          → Success
 *   201 Created     → Resource created successfully
 *   301/302         → Redirect (this is how URL shorteners work!)
 *   400 Bad Request → Client sent invalid data
 *   404 Not Found   → Resource doesn't exist
 *   409 Conflict    → Resource already exists (e.g., duplicate alias)
 *   500 Internal Server Error → Something crashed on our side
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handle "URL not found" errors.
     *
     * @ExceptionHandler(UrlNotFoundException.class) → this method is called
     * automatically when any code throws a UrlNotFoundException.
     *
     * Returns HTTP 404 with a JSON error body like:
     * {
     *     "error": "URL Not Found",
     *     "message": "No URL found for short code: 'abc12xyz'",
     *     "timestamp": "2024-01-15T10:30:00"
     * }
     */
    @ExceptionHandler(UrlNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUrlNotFoundException(
            UrlNotFoundException ex) {

        // Build a clean error response map (will be serialized to JSON)
        Map<String, Object> errorBody = new HashMap<>();
        errorBody.put("error", "URL Not Found");
        errorBody.put("message", ex.getMessage());
        errorBody.put("shortCode", ex.getShortCode());
        errorBody.put("timestamp", LocalDateTime.now().toString());

        // ResponseEntity lets us control HTTP status code + response body
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorBody);
    }

    /**
     * Handle duplicate alias errors.
     *
     * Returns HTTP 409 Conflict when someone tries to use an alias that's taken.
     */
    @ExceptionHandler(DuplicateAliasException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateAliasException(
            DuplicateAliasException ex) {

        Map<String, Object> errorBody = new HashMap<>();
        errorBody.put("error", "Alias Already Taken");
        errorBody.put("message", ex.getMessage());
        errorBody.put("timestamp", LocalDateTime.now().toString());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorBody);
    }

    /**
     * Handle Bean Validation failures (from @NotBlank, @Size, @Pattern etc.)
     *
     * When Spring validates a @RequestBody and it fails,
     * it throws MethodArgumentNotValidException.
     *
     * We collect all field errors and return them together so the client
     * knows exactly what they did wrong.
     *
     * Example response:
     * {
     *     "error": "Validation Failed",
     *     "fieldErrors": {
     *         "originalUrl": "Original URL is required",
     *         "customAlias": "Custom alias can only contain letters, numbers, and hyphens"
     *     }
     * }
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(
            MethodArgumentNotValidException ex) {

        // Collect all field-specific error messages
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            // Key = field name, Value = error message from annotation
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        Map<String, Object> errorBody = new HashMap<>();
        errorBody.put("error", "Validation Failed");
        errorBody.put("fieldErrors", fieldErrors);
        errorBody.put("timestamp", LocalDateTime.now().toString());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorBody);
    }

    /**
     * Catch-all handler for unexpected exceptions.
     * Prevents raw stack traces from leaking to clients (security risk!).
     *
     * In production, you'd log the full exception here for debugging.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {

        Map<String, Object> errorBody = new HashMap<>();
        errorBody.put("error", "Internal Server Error");
        // Don't expose internal details to clients — log them instead
        errorBody.put("message", "Something went wrong. Please try again later.");
        errorBody.put("timestamp", LocalDateTime.now().toString());

        // In real app: logger.error("Unexpected error", ex);
        System.err.println("Unexpected error: " + ex.getMessage());

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorBody);
    }
}
