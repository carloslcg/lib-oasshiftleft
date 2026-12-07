package org.acme.openapi.runtime.result;

import java.util.Objects;
import java.util.Optional;
import org.acme.openapi.runtime.exceptions.ApiError;
import org.acme.openapi.runtime.exceptions.ApiException;
import org.acme.openapi.runtime.exceptions.AuthenticationException;

/**
 * Authentication error (401 Unauthorized).
 *
 * <p>Indicates that authentication is required but credentials are missing or invalid.
 *
 * <p>Example:
 *
 * <pre>{@code
 * Result<User> result = usersApi.getCurrentUser();
 *
 * if (result instanceof AuthenticationError auth) {
 *   System.err.println("Not authenticated: " + auth.detail());
 *   // Redirect to login
 * }
 * }</pre>
 *
 * @param statusCode HTTP status code (must be 401)
 * @param title error title
 * @param detail error detail message
 * @param instance error instance URI
 */
public record AuthenticationError(
        int statusCode, String title, String detail, Optional<String> instance)
        implements ErrorResult, Result<Object> {

    public AuthenticationError {
        if (statusCode != 401) {
            throw new IllegalArgumentException(
                    "Authentication error must have status 401, got: " + statusCode);
        }
        Objects.requireNonNull(title, "title cannot be null");
        Objects.requireNonNull(detail, "detail cannot be null");
        Objects.requireNonNull(instance, "instance cannot be null");
    }

    /**
     * Creates an authentication error.
     *
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @return new AuthenticationError
     */
    public static AuthenticationError of(String title, String detail, String instance) {
        return new AuthenticationError(401, title, detail, Optional.ofNullable(instance));
    }

    /**
     * Creates an authentication error without instance URI.
     *
     * @param title error title
     * @param detail error detail
     * @return new AuthenticationError
     */
    public static AuthenticationError of(String title, String detail) {
        return new AuthenticationError(401, title, detail, Optional.empty());
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new AuthenticationException(apiError);
    }

    // Result interface implementation - delegates to AbstractErrorResult helper methods
    // (For brevity, using inline implementations similar to ValidationError)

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
