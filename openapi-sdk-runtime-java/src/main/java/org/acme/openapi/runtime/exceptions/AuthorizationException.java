package org.acme.openapi.runtime.exceptions;

/**
 * Exception for 403 Forbidden authorization errors.
 *
 * <p>Thrown when the authenticated user lacks permissions to perform the requested operation.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   usersApi.deleteUser(userId);
 * } catch (AuthorizationException e) {
 *   System.err.println("Insufficient permissions: " + e.getDetail());
 *   // Show access denied message
 * }
 * }</pre>
 */
public class AuthorizationException extends ApiException {

    /**
     * Creates an authorization exception.
     *
     * @param error the API error details
     */
    public AuthorizationException(ApiError error) {
        super(error);
    }

    /**
     * Creates an authorization exception with cause.
     *
     * @param error the API error details
     * @param cause the underlying cause
     */
    public AuthorizationException(ApiError error, Throwable cause) {
        super(error, cause);
    }

    /**
     * Creates an authorization exception from basic information.
     *
     * @param title error title
     * @param detail error detail
     */
    public AuthorizationException(String title, String detail) {
        super(403, title, detail);
    }
}
