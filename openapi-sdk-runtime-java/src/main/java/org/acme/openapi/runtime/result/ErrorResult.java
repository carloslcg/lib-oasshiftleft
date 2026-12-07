package org.acme.openapi.runtime.result;

import java.util.Optional;
import org.acme.openapi.runtime.exceptions.ApiException;

/**
 * Base sealed interface for all error results.
 *
 * <p>All error types implement this interface to provide common error information and conversion to
 * exceptions for interoperability.
 *
 * <p>Sealed hierarchy ensures type-safe pattern matching:
 *
 * <pre>{@code
 * ErrorResult error = result.getError();
 *
 * String message = switch (error) {
 *   case ValidationError(var errors) -> "Validation failed: " + errors.size() + " errors";
 *   case RateLimitExceeded(var info) -> "Rate limited. Retry after: " + info.retryAfter();
 *   case AuthenticationError(var detail) -> "Not authenticated: " + detail;
 *   case NotFound(var detail) -> "Not found: " + detail;
 *   case ServerError(var detail) -> "Server error: " + detail;
 *   default -> "Error: " + error.detail();
 * };
 * }</pre>
 */
public sealed interface ErrorResult
        permits ValidationError,
                AuthenticationError,
                AuthorizationError,
                NotFound,
                RateLimitExceeded,
                ServerError,
                ClientError {

    /**
     * Gets the HTTP status code.
     *
     * @return status code (400, 401, 404, 429, 500, etc.)
     */
    int statusCode();

    /**
     * Gets the error title.
     *
     * <p>Short, human-readable error summary (e.g., "Validation Failed", "Not Found").
     *
     * @return error title
     */
    String title();

    /**
     * Gets the detailed error message.
     *
     * <p>More detailed explanation of what went wrong.
     *
     * @return error detail
     */
    String detail();

    /**
     * Gets the error instance URI.
     *
     * <p>URI reference identifying this specific error occurrence for debugging (e.g.,
     * "/errors/validation-20250124-abc123").
     *
     * @return instance URI if present
     */
    Optional<String> instance();

    /**
     * Converts this error to an exception for interop with exception-based code.
     *
     * <p>Example:
     *
     * <pre>{@code
     * try {
     *   User user = result.orElseThrow();
     * } catch (ValidationException e) {
     *   // Handle as exception
     * }
     * }</pre>
     *
     * @return API exception corresponding to this error type
     */
    ApiException toException();
}
