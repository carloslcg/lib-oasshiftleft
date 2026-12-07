package org.acme.openapi.runtime.result;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import org.acme.openapi.runtime.exceptions.ApiError;
import org.acme.openapi.runtime.exceptions.ApiException;
import org.acme.openapi.runtime.exceptions.ServerErrorException;

/**
 * Server error (5xx status codes).
 *
 * <p>Indicates that the API server encountered an error. For 503 Service Unavailable responses,
 * includes Retry-After information (Manifesto Section 3.4).
 *
 * <p>Example:
 *
 * <pre>{@code
 * Result<User> result = usersApi.createUser(newUser);
 *
 * if (result instanceof ServerError serverError) {
 *   if (serverError.isServiceUnavailable() && serverError.retryAfter().isPresent()) {
 *     Duration waitTime = serverError.retryAfter().get();
 *     System.err.println("Service unavailable. Retry after " + waitTime.getSeconds() + "s");
 *     Thread.sleep(waitTime.toMillis());
 *     // Retry...
 *   } else {
 *     System.err.println("Server error: " + serverError.detail());
 *   }
 * }
 * }</pre>
 *
 * @param statusCode HTTP status code (500, 503, etc.)
 * @param title error title
 * @param detail error detail message
 * @param instance error instance URI
 * @param retryAfterSeconds Retry-After value from response headers (for 503)
 */
public record ServerError(
        int statusCode,
        String title,
        String detail,
        Optional<String> instance,
        Optional<Integer> retryAfterSeconds)
        implements ErrorResult, Result<Object> {

    public ServerError {
        if (statusCode < 500 || statusCode >= 600) {
            throw new IllegalArgumentException(
                    "Server error must have 5xx status code, got: " + statusCode);
        }
        Objects.requireNonNull(title, "title cannot be null");
        Objects.requireNonNull(detail, "detail cannot be null");
        Objects.requireNonNull(instance, "instance cannot be null");
        Objects.requireNonNull(retryAfterSeconds, "retryAfterSeconds cannot be null");
    }

    /**
     * Creates a server error with retry-after.
     *
     * @param statusCode HTTP status code (500, 503, etc.)
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @param retryAfterSeconds Retry-After seconds
     * @return new ServerError
     */
    public static ServerError of(
            int statusCode,
            String title,
            String detail,
            String instance,
            Integer retryAfterSeconds) {
        return new ServerError(
                statusCode,
                title,
                detail,
                Optional.ofNullable(instance),
                Optional.ofNullable(retryAfterSeconds));
    }

    /**
     * Creates a server error without retry-after.
     *
     * @param statusCode HTTP status code
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @return new ServerError
     */
    public static ServerError of(int statusCode, String title, String detail, String instance) {
        return new ServerError(
                statusCode, title, detail, Optional.ofNullable(instance), Optional.empty());
    }

    /**
     * Creates a server error without instance URI or retry-after.
     *
     * @param statusCode HTTP status code
     * @param title error title
     * @param detail error detail
     * @return new ServerError
     */
    public static ServerError of(int statusCode, String title, String detail) {
        return new ServerError(statusCode, title, detail, Optional.empty(), Optional.empty());
    }

    /**
     * Gets the Retry-After duration from response headers.
     *
     * <p>Applicable for 503 Service Unavailable responses (Manifesto Section 3.4).
     *
     * @return retry duration if Retry-After header was present
     */
    public Optional<Duration> retryAfter() {
        return retryAfterSeconds.map(Duration::ofSeconds);
    }

    /**
     * Checks if this is a service unavailable (503) error.
     *
     * @return true if status code is 503
     */
    public boolean isServiceUnavailable() {
        return statusCode == 503;
    }

    /**
     * Checks if this error has retry timing information.
     *
     * @return true if Retry-After header was present
     */
    public boolean hasRetryTiming() {
        return retryAfterSeconds.isPresent();
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new ServerErrorException(apiError, retryAfterSeconds.orElse(null));
    }

    // Result interface implementation

    @Override
    public boolean isSuccess() {
        return false;
    }

    @Override
    public Object getValue() {
        throw new IllegalStateException("Error result has no value");
    }

    @Override
    public ErrorResult getError() {
        return this;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <U> Result<U> map(java.util.function.Function<Object, U> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return (Result<U>) this;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <U> Result<U> flatMap(java.util.function.Function<Object, Result<U>> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return (Result<U>) this;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Result<Object> mapError(java.util.function.Function<ErrorResult, ErrorResult> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return (Result<Object>) mapper.apply(this);
    }

    @Override
    public Result<Object> filter(
            java.util.function.Predicate<Object> predicate,
            java.util.function.Supplier<ErrorResult> errorSupplier) {
        return this;
    }

    @Override
    public Object orElse(Object defaultValue) {
        return defaultValue;
    }

    @Override
    public Object orElseGet(java.util.function.Supplier<Object> supplier) {
        Objects.requireNonNull(supplier, "supplier cannot be null");
        return supplier.get();
    }

    @Override
    public Object orElseThrow() {
        throw toException();
    }

    @Override
    public <X extends Throwable> Object orElseThrow(
            java.util.function.Supplier<X> exceptionSupplier) throws X {
        Objects.requireNonNull(exceptionSupplier, "exceptionSupplier cannot be null");
        throw exceptionSupplier.get();
    }

    @Override
    public Result<Object> onSuccess(java.util.function.Consumer<Object> action) {
        Objects.requireNonNull(action, "action cannot be null");
        return this;
    }

    @Override
    public Result<Object> onError(java.util.function.Consumer<ErrorResult> action) {
        Objects.requireNonNull(action, "action cannot be null");
        action.accept(this);
        return this;
    }

    @Override
    public <U> U fold(
            java.util.function.Function<Object, U> successMapper,
            java.util.function.Function<ErrorResult, U> errorMapper) {
        Objects.requireNonNull(successMapper, "successMapper cannot be null");
        Objects.requireNonNull(errorMapper, "errorMapper cannot be null");
        return errorMapper.apply(this);
    }

    @Override
    public Result<Object> recover(
            java.util.function.Function<ErrorResult, Object> recoveryFunction) {
        Objects.requireNonNull(recoveryFunction, "recoveryFunction cannot be null");
        return new Success<>(recoveryFunction.apply(this));
    }

    @Override
    public Result<Object> recoverWith(
            java.util.function.Function<ErrorResult, Result<Object>> recoveryFunction) {
        Objects.requireNonNull(recoveryFunction, "recoveryFunction cannot be null");
        return recoveryFunction.apply(this);
    }

    @Override
    public Optional<Object> toOptional() {
        return Optional.empty();
    }

    @Override
    public java.util.stream.Stream<Object> stream() {
        return java.util.stream.Stream.empty();
    }
}
