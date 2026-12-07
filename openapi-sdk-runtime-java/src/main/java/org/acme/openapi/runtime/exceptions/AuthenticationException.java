package org.acme.openapi.runtime.exceptions;

/**
 * Exception for 401 Unauthorized authentication errors.
 *
 * <p>Thrown when the API requires authentication but credentials are missing or invalid.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   User user = usersApi.getCurrentUser();
 * } catch (AuthenticationException e) {
 *   System.err.println("Authentication required: " + e.getDetail());
 *   // Redirect to login page or refresh token
 * }
 * }</pre>
 */
public class AuthenticationException extends ApiException {

    /**
     * Creates an authentication exception.
     *
     * @param error the API error details
     */
    public AuthenticationException(ApiError error) {
        super(error);
    }

    /**
     * Creates an authentication exception with cause.
     *
     * @param error the API error details
     * @param cause the underlying cause
     */
    public AuthenticationException(ApiError error, Throwable cause) {
        super(error, cause);
    }

    /**
     * Creates an authentication exception from basic information.
     *
     * @param title error title
     * @param detail error detail
     */
    public AuthenticationException(String title, String detail) {
        super(401, title, detail);
    }
}
