package org.acme.openapi.runtime.exceptions;

/**
 * Exception for 400 Bad Request and 422 Unprocessable Entity validation errors.
 *
 * <p>Thrown when the API returns validation errors with field-level details.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * try {
 *   User user = usersApi.createUser(newUser);
 * } catch (ValidationException e) {
 *   System.err.println("Validation failed: " + e.getDetail());
 *
 *   // Access field-level errors
 *   for (var fieldError : e.getFieldErrors()) {
 *     System.err.println("  " + fieldError.field() + ": " + fieldError.message());
 *   }
 * }
 * }</pre>
 */
public class ValidationException extends ApiException {

    /**
     * Creates a validation exception.
     *
     * @param error the API error with validation details
     */
    public ValidationException(ApiError error) {
        super(error);
    }

    /**
     * Creates a validation exception with cause.
     *
     * @param error the API error with validation details
     * @param cause the underlying cause
     */
    public ValidationException(ApiError error, Throwable cause) {
        super(error, cause);
    }

    /**
     * Creates a validation exception from basic information.
     *
     * @param status HTTP status code (400 or 422)
     * @param title error title
     * @param detail error detail
     */
    public ValidationException(int status, String title, String detail) {
        super(status, title, detail);
    }
}
