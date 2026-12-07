package org.acme.openapi.runtime.exceptions;

/**
 * Exception for 404 Not Found errors.
 *
 * <p>Thrown when the requested resource does not exist.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   User user = usersApi.getUser(userId);
 * } catch (NotFoundException e) {
 *   System.err.println("User not found: " + e.getDetail());
 *   // Show not found page
 * }
 * }</pre>
 */
public class NotFoundException extends ApiException {

    /**
     * Creates a not found exception.
     *
     * @param error the API error details
     */
    public NotFoundException(ApiError error) {
        super(error);
    }

    /**
     * Creates a not found exception with cause.
     *
     * @param error the API error details
     * @param cause the underlying cause
     */
    public NotFoundException(ApiError error, Throwable cause) {
        super(error, cause);
    }

    /**
     * Creates a not found exception from basic information.
     *
     * @param title error title
     * @param detail error detail
     */
    public NotFoundException(String title, String detail) {
        super(404, title, detail);
    }
}
