package org.acme.openapi.runtime.exceptions;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Standard API error response following Manifesto Section 4.1.
 *
 * <p>Represents structured error responses with consistent format across all API endpoints:
 *
 * <pre>{@code
 * {
 *   "status": 422,
 *   "title": "Validation Failed",
 *   "detail": "Request contains invalid user data",
 *   "instance": "/errors/validation-20250122-xyz789",
 *   "errors": [
 *     {
 *       "field": "email",
 *       "message": "Email address is already in use",
 *       "code": "EMAIL_DUPLICATE"
 *     }
 *   ]
 * }
 * }</pre>
 *
 * @param status HTTP status code
 * @param title short, human-readable error summary
 * @param detail detailed error explanation
 * @param instance URI reference identifying specific error occurrence
 * @param errors field-level validation errors (for 400/422 responses)
 */
public record ApiError(
        int status,
        String title,
        String detail,
        Optional<String> instance,
        List<FieldError> errors) {

    /**
     * Creates an API error with field-level validation errors.
     *
     * @param status HTTP status code
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @param errors field errors
     * @return new ApiError
     */
    public static ApiError of(
            int status, String title, String detail, String instance, List<FieldError> errors) {
        return new ApiError(
                status,
                title,
                detail,
                Optional.ofNullable(instance),
                errors != null ? errors : List.of());
    }

    /**
     * Creates an API error without field-level errors.
     *
     * @param status HTTP status code
     * @param title error title
     * @param detail error detail
     * @return new ApiError
     */
    public static ApiError of(int status, String title, String detail) {
        return new ApiError(status, title, detail, Optional.empty(), List.of());
    }

    /**
     * Creates an API error with instance URI but no field errors.
     *
     * @param status HTTP status code
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @return new ApiError
     */
    public static ApiError of(int status, String title, String detail, String instance) {
        return new ApiError(status, title, detail, Optional.ofNullable(instance), List.of());
    }

    /**
     * Checks if this is a validation error with field-level details.
     *
     * @return true if errors list is not empty
     */
    public boolean hasFieldErrors() {
        return errors != null && !errors.isEmpty();
    }

    /**
     * Gets field errors as an unmodifiable list.
     *
     * @return field errors
     */
    @Override
    public List<FieldError> errors() {
        return Collections.unmodifiableList(errors != null ? errors : List.of());
    }

    /**
     * Field-level validation error.
     *
     * @param field field name that failed validation
     * @param message human-readable error message
     * @param code machine-readable error code
     */
    public record FieldError(String field, String message, Optional<String> code) {

        /**
         * Creates a field error with all details.
         *
         * @param field field name
         * @param message error message
         * @param code error code
         * @return new FieldError
         */
        public static FieldError of(String field, String message, String code) {
            return new FieldError(field, message, Optional.ofNullable(code));
        }

        /**
         * Creates a field error without error code.
         *
         * @param field field name
         * @param message error message
         * @return new FieldError
         */
        public static FieldError of(String field, String message) {
            return new FieldError(field, message, Optional.empty());
        }
    }
}
