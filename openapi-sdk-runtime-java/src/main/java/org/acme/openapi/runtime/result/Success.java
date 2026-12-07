package org.acme.openapi.runtime.result;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Successful API result containing the response value.
 *
 * <p>Represents a successful API operation with the returned data.
 *
 * <p>Example:
 *
 * <pre>{@code
 * Success<User> success = new Success<>(user);
 * User value = success.value();
 *
 * // Transform value
 * Result<UserDto> dtoResult = success.map(user -> toDto(user));
 *
 * // Chain operations
 * Result<Order> orderResult = success.flatMap(user ->
 *   ordersApi.createOrder(user.id(), order)
 * );
 * }</pre>
 *
 * @param <T> the type of result data
 * @param value the successful result value
 */
public record Success<T>(T value) implements Result<T> {

    public Success {
        // Value can be null for Result<Void>
    }

    @Override
    public boolean isSuccess() {
        return true;
    }

    @Override
    public T getValue() {
        return value;
    }

    @Override
    public ErrorResult getError() {
        throw new IllegalStateException("Success result has no error");
    }

    @Override
    public <U> Result<U> map(Function<T, U> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return new Success<>(mapper.apply(value));
    }

    @Override
    public <U> Result<U> flatMap(Function<T, Result<U>> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return mapper.apply(value);
    }

    @Override
    public Result<T> mapError(Function<ErrorResult, ErrorResult> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return this; // No error to map
    }

    @Override
    public Result<T> filter(Predicate<T> predicate, Supplier<ErrorResult> errorSupplier) {
        Objects.requireNonNull(predicate, "predicate cannot be null");
        Objects.requireNonNull(errorSupplier, "errorSupplier cannot be null");

        if (predicate.test(value)) {
            return this;
        } else {
            ErrorResult error = errorSupplier.get();
            // Cast error to Result - will be one of the error record types
            return (Result<T>) error;
        }
    }

    @Override
    public T orElse(T defaultValue) {
        return value;
    }

    @Override
    public T orElseGet(Supplier<T> supplier) {
        Objects.requireNonNull(supplier, "supplier cannot be null");
        return value;
    }

    @Override
    public T orElseThrow() {
        return value;
    }

    @Override
    public <X extends Throwable> T orElseThrow(Supplier<X> exceptionSupplier) throws X {
        Objects.requireNonNull(exceptionSupplier, "exceptionSupplier cannot be null");
        return value;
    }

    @Override
    public Result<T> onSuccess(Consumer<T> action) {
        Objects.requireNonNull(action, "action cannot be null");
        action.accept(value);
        return this;
    }

    @Override
    public Result<T> onError(Consumer<ErrorResult> action) {
        Objects.requireNonNull(action, "action cannot be null");
        return this; // No error to handle
    }

    @Override
    public <U> U fold(Function<T, U> successMapper, Function<ErrorResult, U> errorMapper) {
        Objects.requireNonNull(successMapper, "successMapper cannot be null");
        Objects.requireNonNull(errorMapper, "errorMapper cannot be null");
        return successMapper.apply(value);
    }

    @Override
    public Result<T> recover(Function<ErrorResult, T> recoveryFunction) {
        Objects.requireNonNull(recoveryFunction, "recoveryFunction cannot be null");
        return this; // Already successful, no recovery needed
    }

    @Override
    public Result<T> recoverWith(Function<ErrorResult, Result<T>> recoveryFunction) {
        Objects.requireNonNull(recoveryFunction, "recoveryFunction cannot be null");
        return this; // Already successful, no recovery needed
    }

    @Override
    public Optional<T> toOptional() {
        return Optional.of(value);
    }

    @Override
    public Stream<T> stream() {
        return Stream.of(value);
    }
}
