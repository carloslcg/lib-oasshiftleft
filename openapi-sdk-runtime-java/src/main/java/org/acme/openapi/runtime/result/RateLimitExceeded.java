package org.acme.openapi.runtime.result;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.acme.openapi.runtime.RateLimitInfo;
import org.acme.openapi.runtime.exceptions.ApiError;
import org.acme.openapi.runtime.exceptions.ApiException;
import org.acme.openapi.runtime.exceptions.RateLimitExceededException;

/**
 * Rate limit exceeded error (429 Too Many Requests).
 *
 * <p>Indicates that the client has exceeded the API rate limit. Includes rate limit information and
 * retry timing from response headers (Manifesto Section 10.1 and 3.4).
 *
 * <p>Example:
 *
 * <pre>{@code
 * Result<List<User>> result = usersApi.getUsers();
 *
 * if (result instanceof RateLimitExceeded rateLimit) {
 *   Duration waitTime = rateLimit.calculateWaitTime().orElse(Duration.ofMinutes(1));
 *   System.err.println("Rate limited. Retry after " + waitTime.getSeconds() + "s");
 *
 *   Thread.sleep(waitTime.toMillis());
 *   // Retry...
 * }
 * }</pre>
 *
 * @param statusCode HTTP status code (must be 429)
 * @param title error title
 * @param detail error detail message
 * @param instance error instance URI
 * @param rateLimitInfo rate limit information from response headers
 */
public record RateLimitExceeded(
        int statusCode,
        String title,
        String detail,
        Optional<String> instance,
        RateLimitInfo rateLimitInfo)
        implements ErrorResult, Result<Object> {

    public RateLimitExceeded {
        if (statusCode != 429) {
            throw new IllegalArgumentException(
                    "Rate limit error must have status 429, got: " + statusCode);
        }
        Objects.requireNonNull(title, "title cannot be null");
        Objects.requireNonNull(detail, "detail cannot be null");
        Objects.requireNonNull(instance, "instance cannot be null");
        Objects.requireNonNull(rateLimitInfo, "rateLimitInfo cannot be null");
    }

    /**
     * Creates a rate limit exceeded error.
     *
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @param rateLimitInfo rate limit information
     * @return new RateLimitExceeded
     */
    public static RateLimitExceeded of(
            String title, String detail, String instance, RateLimitInfo rateLimitInfo) {
        return new RateLimitExceeded(
                429, title, detail, Optional.ofNullable(instance), rateLimitInfo);
    }

    /**
     * Creates a rate limit exceeded error without instance URI.
     *
     * @param title error title
     * @param detail error detail
     * @param rateLimitInfo rate limit information
     * @return new RateLimitExceeded
     */
    public static RateLimitExceeded of(String title, String detail, RateLimitInfo rateLimitInfo) {
        return new RateLimitExceeded(429, title, detail, Optional.empty(), rateLimitInfo);
    }

    /**
     * Gets the Retry-After duration from response headers.
     *
     * <p>Indicates how long to wait before retrying the request (Manifesto Section 3.4).
     *
     * @return retry duration if Retry-After header was present
     */
    public Optional<Duration> retryAfter() {
        return rateLimitInfo.retryAfter().map(Duration::ofSeconds);
    }

    /**
     * Gets the time when the rate limit resets.
     *
     * @return reset time if X-RateLimit-Reset header was present
     */
    public Optional<Instant> resetTime() {
        return rateLimitInfo.resetTime();
    }

    /**
     * Calculates how long to wait before retrying.
     *
     * <p>Uses Retry-After header if available, otherwise calculates from reset time.
     *
     * @return duration to wait before retry
     */
    public Optional<Duration> calculateWaitTime() {
        // Prefer Retry-After header
        Optional<Duration> retry = retryAfter();
        if (retry.isPresent()) {
            return retry;
        }

        // Calculate from reset time
        return resetTime()
                .map(reset -> Duration.between(Instant.now(), reset))
                .filter(duration -> duration.isPositive());
    }

    /**
     * Gets the number of requests remaining.
     *
     * @return remaining requests if X-RateLimit-Remaining header was present
     */
    public Optional<Integer> remaining() {
        return rateLimitInfo.remaining();
    }

    /**
     * Gets the rate limit (max requests allowed).
     *
     * @return rate limit if X-RateLimit-Limit header was present
     */
    public Optional<Integer> limit() {
        return rateLimitInfo.limit();
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new RateLimitExceededException(apiError, rateLimitInfo);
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
