package org.acme.openapi.runtime.result;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Sealed result type for API operations following Railway-Oriented Programming.
 *
 * <p>Represents either successful response or typed error following Manifesto Section 4.1. Enables
 * type-safe, functional error handling without exceptions.
 *
 * <p>Usage with pattern matching (recommended):
 *
 * <pre>{@code
 * Result<User> result = usersApi.createUser(newUser);
 *
 * return switch (result) {
 *   case Success(var user) -> processUser(user);
 *   case ValidationError(var errors) -> handleValidation(errors);
 *   case RateLimitExceeded(var info) -> retry(info);
 *   case NotFound(var detail) -> handleNotFound(detail);
 *   case ServerError(var detail) -> handleServerError(detail);
 *   // Compiler enforces exhaustiveness!
 * };
 * }</pre>
 *
 * <p>Functional composition:
 *
 * <pre>{@code
 * Result<UserDto> dtoResult = usersApi.createUser(newUser)
 *     .map(user -> toDto(user))
 *     .onSuccess(dto -> logger.info("Created: {}", dto.id()))
 *     .onError(error -> logger.error("Failed: {}", error.detail()));
 * }</pre>
 *
 * @param <T> the type of successful result data
 */
public sealed interface Result<T>
        permits Success,
                ValidationError,
                AuthenticationError,
                AuthorizationError,
                NotFound,
                RateLimitExceeded,
                ServerError,
                ClientError {

    /**
     * Checks if this result is successful.
     *
     * @return true if Success
     */
    boolean isSuccess();

    /**
     * Checks if this result is an error.
     *
     * @return true if any error type
     */
    default boolean isError() {
        return !isSuccess();
    }

    /**
     * Gets the success value if present.
     *
     * @return success value
     * @throws IllegalStateException if result is an error
     */
    T getValue();

    /**
     * Gets the error if present.
     *
     * @return error result
     * @throws IllegalStateException if result is successful
     */
    ErrorResult getError();

    /**
     * Transforms the success value if present.
     *
     * <p>If this is an error, returns the error unchanged.
     *
     * @param mapper transformation function
     * @param <U> new value type
     * @return new Result with transformed value or original error
     */
    <U> Result<U> map(Function<T, U> mapper);

    /**
     * Transforms the success value with function that returns Result.
     *
     * <p>Enables chaining of operations that may fail. If this is an error, returns the error
     * unchanged.
     *
     * @param mapper transformation function
     * @param <U> new value type
     * @return flattened Result
     */
    <U> Result<U> flatMap(Function<T, Result<U>> mapper);

    /**
     * Transforms the error if present.
     *
     * <p>If this is successful, returns the success unchanged.
     *
     * @param mapper error transformation function
     * @return new Result with transformed error or original success
     */
    Result<T> mapError(Function<ErrorResult, ErrorResult> mapper);

    /**
     * Filters the success value with a predicate.
     *
     * <p>If successful and predicate passes, returns success. If successful but predicate fails,
     * returns error. If already error, returns error unchanged.
     *
     * @param predicate filter condition
     * @param errorSupplier supplier for error if predicate fails
     * @return filtered Result
     */
    Result<T> filter(
            java.util.function.Predicate<T> predicate, Supplier<ErrorResult> errorSupplier);

    /**
     * Gets the value or returns default.
     *
     * @param defaultValue default value if error
     * @return value or default
     */
    T orElse(T defaultValue);

    /**
     * Gets the value or computes default.
     *
     * @param supplier default value supplier
     * @return value or computed default
     */
    T orElseGet(Supplier<T> supplier);

    /**
     * Gets the value or throws exception.
     *
     * <p>Converts the error to an ApiException using {@link ErrorResult#toException()}.
     *
     * @return value
     * @throws org.acme.openapi.runtime.exceptions.ApiException if result is an error
     */
    T orElseThrow();

    /**
     * Gets the value or throws custom exception.
     *
     * @param exceptionSupplier exception supplier
     * @param <X> exception type
     * @return value
     * @throws X if result is an error
     */
    <X extends Throwable> T orElseThrow(Supplier<X> exceptionSupplier) throws X;

    /**
     * Executes action if successful.
     *
     * @param action action to execute with value
     * @return this result for chaining
     */
    Result<T> onSuccess(Consumer<T> action);

    /**
     * Executes action if error.
     *
     * @param action action to execute with error
     * @return this result for chaining
     */
    Result<T> onError(Consumer<ErrorResult> action);

    /**
     * Folds the result into a single value.
     *
     * <p>Applies successMapper if successful, errorMapper if error.
     *
     * @param successMapper success transformation
     * @param errorMapper error transformation
     * @param <U> result type
     * @return folded value
     */
    <U> U fold(Function<T, U> successMapper, Function<ErrorResult, U> errorMapper);

    /**
     * Recovers from error with a fallback value.
     *
     * <p>If successful, returns success unchanged. If error, applies recovery function.
     *
     * @param recoveryFunction function to recover from error
     * @return recovered Result
     */
    Result<T> recover(Function<ErrorResult, T> recoveryFunction);

    /**
     * Recovers from error with a fallback Result.
     *
     * <p>If successful, returns success unchanged. If error, applies recovery function that returns
     * a new Result.
     *
     * @param recoveryFunction function to recover from error
     * @return recovered Result
     */
    Result<T> recoverWith(Function<ErrorResult, Result<T>> recoveryFunction);

    /**
     * Converts this Result to java.util.Optional.
     *
     * <p>Returns Optional.of(value) if successful, Optional.empty() if error.
     *
     * @return Optional containing value or empty
     */
    java.util.Optional<T> toOptional();

    /**
     * Converts this Result to java.util.stream.Stream.
     *
     * <p>Returns stream with single element if successful, empty stream if error.
     *
     * @return Stream containing value or empty
     */
    java.util.stream.Stream<T> stream();
}
