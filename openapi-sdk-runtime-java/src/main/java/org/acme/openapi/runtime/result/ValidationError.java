package org.acme.openapi.runtime.result;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.acme.openapi.runtime.exceptions.ApiError;
import org.acme.openapi.runtime.exceptions.ApiException;
import org.acme.openapi.runtime.exceptions.ValidationException;

/**
 * Validation error with field-level details (400 Bad Request, 422 Unprocessable Entity).
 *
 * <p>Represents validation failures with detailed field-level error information.
 *
 * <p>Example:
 *
 * <pre>{@code
 * Result<User> result = usersApi.createUser(newUser);
 *
 * if (result instanceof ValidationError validationError) {
 *   for (var fieldError : validationError.fieldErrors()) {
 *     System.err.println(fieldError.field() + ": " + fieldError.message());
 *   }
 * }
 * }</pre>
 *
 * @param statusCode HTTP status code (400 or 422)
 * @param title error title
 * @param detail error detail message
 * @param instance error instance URI
 * @param fieldErrors list of field-level validation errors
 */
public record ValidationError(
        int statusCode,
        String title,
        String detail,
        Optional<String> instance,
        List<FieldError> fieldErrors)
        implements ErrorResult, Result<Object> {

    public ValidationError {
        if (statusCode != 400 && statusCode != 422) {
            throw new IllegalArgumentException(
                    "Validation error must have status 400 or 422, got: " + statusCode);
        }
        Objects.requireNonNull(title, "title cannot be null");
        Objects.requireNonNull(detail, "detail cannot be null");
        Objects.requireNonNull(instance, "instance cannot be null");
        fieldErrors = fieldErrors != null ? List.copyOf(fieldErrors) : List.of();
    }

    /**
     * Creates a validation error with field errors.
     *
     * @param statusCode HTTP status code (400 or 422)
     * @param title error title
     * @param detail error detail
     * @param instance error instance URI
     * @param fieldErrors field errors
     * @return new ValidationError
     */
    public static ValidationError of(
            int statusCode,
            String title,
            String detail,
            String instance,
            List<FieldError> fieldErrors) {
        return new ValidationError(
                statusCode, title, detail, Optional.ofNullable(instance), fieldErrors);
    }

    /**
     * Creates a validation error without instance URI.
     *
     * @param statusCode HTTP status code
     * @param title error title
     * @param detail error detail
     * @param fieldErrors field errors
     * @return new ValidationError
     */
    public static ValidationError of(
            int statusCode, String title, String detail, List<FieldError> fieldErrors) {
        return new ValidationError(statusCode, title, detail, Optional.empty(), fieldErrors);
    }

    /**
     * Gets field errors as unmodifiable list.
     *
     * @return field errors
     */
    @Override
    public List<FieldError> fieldErrors() {
        return Collections.unmodifiableList(fieldErrors);
    }

    /**
     * Checks if this error has field-level validation errors.
     *
     * @return true if field errors are present
     */
    public boolean hasFieldErrors() {
        return fieldErrors != null && !fieldErrors.isEmpty();
    }

    @Override
    public ApiException toException() {
        List<ApiError.FieldError> apiFieldErrors =
                fieldErrors.stream()
                        .map(
                                fe ->
                                        ApiError.FieldError.of(
                                                fe.field(), fe.message(), fe.code().orElse(null)))
                        .toList();

        ApiError apiError =
                ApiError.of(statusCode, title, detail, instance.orElse(null), apiFieldErrors);
        return new ValidationException(apiError);
    }

    // Result interface implementation - all methods delegate to error behavior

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
    public <U> Result<U> map(Function<Object, U> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return (Result<U>) this; // Error unchanged
    }

    @Override
    @SuppressWarnings("unchecked")
    public <U> Result<U> flatMap(Function<Object, Result<U>> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        return (Result<U>) this; // Error unchanged
    }

    @Override
    @SuppressWarnings("unchecked")
    public Result<Object> mapError(Function<ErrorResult, ErrorResult> mapper) {
        Objects.requireNonNull(mapper, "mapper cannot be null");
        ErrorResult mapped = mapper.apply(this);
        return (Result<Object>) mapped;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Result<Object> filter(Predicate<Object> predicate, Supplier<ErrorResult> errorSupplier) {
        Objects.requireNonNull(predicate, "predicate cannot be null");
        Objects.requireNonNull(errorSupplier, "errorSupplier cannot be null");
        return this; // Already error
    }

    @Override
    public Object orElse(Object defaultValue) {
        return defaultValue;
    }

    @Override
    public Object orElseGet(Supplier<Object> supplier) {
        Objects.requireNonNull(supplier, "supplier cannot be null");
        return supplier.get();
    }

    @Override
    public Object orElseThrow() {
        throw toException();
    }

    @Override
    public <X extends Throwable> Object orElseThrow(Supplier<X> exceptionSupplier) throws X {
        Objects.requireNonNull(exceptionSupplier, "exceptionSupplier cannot be null");
        throw exceptionSupplier.get();
    }

    @Override
    public Result<Object> onSuccess(Consumer<Object> action) {
        Objects.requireNonNull(action, "action cannot be null");
        return this; // No success to handle
    }

    @Override
    public Result<Object> onError(Consumer<ErrorResult> action) {
        Objects.requireNonNull(action, "action cannot be null");
        action.accept(this);
        return this;
    }

    @Override
    public <U> U fold(Function<Object, U> successMapper, Function<ErrorResult, U> errorMapper) {
        Objects.requireNonNull(successMapper, "successMapper cannot be null");
        Objects.requireNonNull(errorMapper, "errorMapper cannot be null");
        return errorMapper.apply(this);
    }

    @Override
    public Result<Object> recover(Function<ErrorResult, Object> recoveryFunction) {
        Objects.requireNonNull(recoveryFunction, "recoveryFunction cannot be null");
        Object recovered = recoveryFunction.apply(this);
        return new Success<>(recovered);
    }

    @Override
    public Result<Object> recoverWith(Function<ErrorResult, Result<Object>> recoveryFunction) {
        Objects.requireNonNull(recoveryFunction, "recoveryFunction cannot be null");
        return recoveryFunction.apply(this);
    }

    @Override
    public Optional<Object> toOptional() {
        return Optional.empty();
    }

    @Override
    public Stream<Object> stream() {
        return Stream.empty();
    }

    /**
     * Field-level validation error.
     *
     * @param field field name that failed validation
     * @param message human-readable error message
     * @param code machine-readable error code
     */
    public record FieldError(String field, String message, Optional<String> code) {

        public FieldError {
            Objects.requireNonNull(field, "field cannot be null");
            Objects.requireNonNull(message, "message cannot be null");
            Objects.requireNonNull(code, "code cannot be null");
        }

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
