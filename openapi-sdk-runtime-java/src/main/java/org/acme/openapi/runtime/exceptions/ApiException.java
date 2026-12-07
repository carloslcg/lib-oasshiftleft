package org.acme.openapi.runtime.exceptions;

import java.util.Optional;

/**
 * Base exception for all API-related errors.
 *
 * <p>Wraps structured API error responses following Manifesto Section 4.1 standard error schema.
 * All API exceptions contain the parsed {@link ApiError} with status, title, detail, and optional
 * field-level validation errors.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   User user = usersApi.createUser(newUser);
 * } catch (ValidationException e) {
 *   // 422 validation error with field-level details
 *   System.err.println(e.getTitle() + ": " + e.getDetail());
 *   e.getFieldErrors().forEach(err ->
 *     System.err.println("  " + err.field() + ": " + err.message())
 *   );
 * } catch (AuthenticationException e) {
 *   // 401 authentication error
 *   System.err.println("Not authenticated: " + e.getDetail());
 * } catch (ApiException e) {
 *   // Other API errors
 *   System.err.println("API error " + e.getStatusCode() + ": " + e.getDetail());
 * }
 * }</pre>
 */
public class ApiException extends RuntimeException {

    private final ApiError error;

    /**
     * Creates an API exception from structured error response.
     *
     * @param error the API error details
     */
    public ApiException(ApiError error) {
        super(formatMessage(error));
        this.error = error;
    }

    /**
     * Creates an API exception with cause.
     *
     * @param error the API error details
     * @param cause the underlying cause
     */
    public ApiException(ApiError error, Throwable cause) {
        super(formatMessage(error), cause);
        this.error = error;
    }

    /**
     * Creates an API exception from basic error information.
     *
     * @param status HTTP status code
     * @param title error title
     * @param detail error detail
     */
    public ApiException(int status, String title, String detail) {
        this(ApiError.of(status, title, detail));
    }

    /**
     * Gets the structured API error.
     *
     * @return the API error
     */
    public ApiError getError() {
        return error;
    }

    /**
     * Gets the HTTP status code.
     *
     * @return status code
     */
    public int getStatusCode() {
        return error.status();
    }

    /**
     * Gets the error title.
     *
     * @return error title
     */
    public String getTitle() {
        return error.title();
    }

    /**
     * Gets the error detail message.
     *
     * @return error detail
     */
    public String getDetail() {
        return error.detail();
    }

    /**
     * Gets the error instance URI.
     *
     * @return instance URI if present
     */
    public Optional<String> getInstance() {
        return error.instance();
    }

    /**
     * Checks if this exception has field-level validation errors.
     *
     * @return true if field errors are present
     */
    public boolean hasFieldErrors() {
        return error.hasFieldErrors();
    }

    /**
     * Gets field-level validation errors.
     *
     * @return list of field errors
     */
    public java.util.List<ApiError.FieldError> getFieldErrors() {
        return error.errors();
    }

    private static String formatMessage(ApiError error) {
        return String.format(
                "API Error %d: %s - %s", error.status(), error.title(), error.detail());
    }
}
