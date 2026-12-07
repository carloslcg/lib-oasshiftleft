package org.acme.openapi.runtime.result;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.acme.openapi.runtime.exceptions.ApiException;
import org.acme.openapi.runtime.exceptions.ValidationException;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ValidationError Result Type Tests")
class ValidationErrorTest implements WithAssertions {

    @Nested
    @DisplayName("Construction")
    class Construction {

        @Test
        @DisplayName("should create validation error with 400 status")
        void shouldCreateWith400() {
            var error = ValidationError.of(400, "Bad Request", "Invalid input", null, List.of());

            assertThat(error.statusCode()).isEqualTo(400);
            assertThat(error.title()).isEqualTo("Bad Request");
            assertThat(error.detail()).isEqualTo("Invalid input");
            assertThat(error.instance()).isEmpty();
            assertThat(error.fieldErrors()).isEmpty();
        }

        @Test
        @DisplayName("should create validation error with 422 status")
        void shouldCreateWith422() {
            var error =
                    ValidationError.of(
                            422, "Unprocessable Entity", "Invalid data", null, List.of());

            assertThat(error.statusCode()).isEqualTo(422);
        }

        @Test
        @DisplayName("should create with field errors")
        void shouldCreateWithFieldErrors() {
            var fieldErrors =
                    List.of(
                            ValidationError.FieldError.of("email", "Must be valid email", null),
                            ValidationError.FieldError.of("age", "Must be positive", "POSITIVE"));

            var error = ValidationError.of(400, "Bad Request", "Invalid input", null, fieldErrors);

            assertThat(error.fieldErrors()).hasSize(2);
            assertThat(error.fieldErrors().get(0).field()).isEqualTo("email");
            assertThat(error.fieldErrors().get(1).code()).contains("POSITIVE");
        }

        @Test
        @DisplayName("should reject invalid status codes")
        void shouldRejectInvalidStatus() {
            assertThatThrownBy(() -> ValidationError.of(200, "OK", "Success", null, List.of()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must have status 400 or 422");

            assertThatThrownBy(
                            () -> ValidationError.of(500, "Error", "Server error", null, List.of()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("must have status 400 or 422");
        }

        @Test
        @DisplayName("should reject null required fields")
        void shouldRejectNullFields() {
            assertThatThrownBy(() -> ValidationError.of(400, null, "detail", null, List.of()))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("title cannot be null");

            assertThatThrownBy(() -> ValidationError.of(400, "title", null, null, List.of()))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("detail cannot be null");
        }

        @Test
        @DisplayName("should handle null field errors as empty list")
        void shouldHandleNullFieldErrors() {
            var error = ValidationError.of(400, "Bad Request", "Invalid input", null, null);

            assertThat(error.fieldErrors()).isEmpty();
        }
    }

    @Nested
    @DisplayName("FieldError Construction")
    class FieldErrorConstruction {

        @Test
        @DisplayName("should create field error with all fields")
        void shouldCreateComplete() {
            var fieldError =
                    ValidationError.FieldError.of("email", "Invalid format", "EMAIL_FORMAT");

            assertThat(fieldError.field()).isEqualTo("email");
            assertThat(fieldError.message()).isEqualTo("Invalid format");
            assertThat(fieldError.code()).contains("EMAIL_FORMAT");
        }

        @Test
        @DisplayName("should create field error without code")
        void shouldCreateWithoutCode() {
            var fieldError = ValidationError.FieldError.of("email", "Invalid format", null);

            assertThat(fieldError.code()).isEmpty();
        }

        @Test
        @DisplayName("should reject null required fields")
        void shouldRejectNullFields() {
            assertThatThrownBy(() -> ValidationError.FieldError.of(null, "message", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("field cannot be null");

            assertThatThrownBy(() -> ValidationError.FieldError.of("field", null, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("message cannot be null");
        }
    }

    @Nested
    @DisplayName("Result Interface Implementation")
    class ResultInterfaceImpl {

        @Test
        @DisplayName("should return false for isSuccess")
        void shouldReturnFalseForIsSuccess() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThat(error.isSuccess()).isFalse();
            assertThat(error.isError()).isTrue();
        }

        @Test
        @DisplayName("getValue should throw IllegalStateException")
        void getValueShouldThrow() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThatThrownBy(error::getValue)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Error result has no value");
        }

        @Test
        @DisplayName("getError should return itself")
        void getErrorShouldReturnSelf() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThat(error.getError()).isSameAs(error);
        }
    }

    @Nested
    @DisplayName("Functional Operations on Errors")
    class FunctionalOps {

        @Test
        @DisplayName("map should return error unchanged")
        void mapShouldReturnUnchanged() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<String> mapped = error.map(obj -> "transformed");

            assertThat(mapped).isSameAs(error);
        }

        @Test
        @DisplayName("flatMap should return error unchanged")
        void flatMapShouldReturnUnchanged() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<String> mapped = error.flatMap(obj -> new Success<>("transformed"));

            assertThat(mapped).isSameAs(error);
        }

        @Test
        @DisplayName("mapError should transform error")
        void mapErrorShouldTransform() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<Object> mapped =
                    error.mapError(e -> NotFound.of("Not Found", "Transformed error"));

            assertThat(mapped).isInstanceOf(NotFound.class);
            assertThat(((NotFound) mapped).title()).isEqualTo("Not Found");
        }

        @Test
        @DisplayName("filter should return error unchanged")
        void filterShouldReturnUnchanged() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<Object> filtered =
                    error.filter(
                            obj -> true,
                            () -> ClientError.of(400, "Failed", "Should not be called", null));

            assertThat(filtered).isSameAs(error);
        }
    }

    @Nested
    @DisplayName("Terminal Operations on Errors")
    class TerminalOps {

        @Test
        @DisplayName("orElse should return default value")
        void orElseShouldReturnDefault() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThat(error.orElse("default")).isEqualTo("default");
        }

        @Test
        @DisplayName("orElseGet should call supplier")
        void orElseGetShouldCallSupplier() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThat(error.orElseGet(() -> "supplied")).isEqualTo("supplied");
        }

        @Test
        @DisplayName("orElseThrow should throw ApiException")
        void orElseThrowShouldThrowApiException() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThatThrownBy(error::orElseThrow)
                    .isInstanceOf(ValidationException.class)
                    .hasMessageContaining("Invalid");
        }

        @Test
        @DisplayName("orElseThrow with supplier should throw custom exception")
        void orElseThrowWithSupplierShouldThrowCustom() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThatThrownBy(
                            () ->
                                    error.orElseThrow(
                                            () -> new IllegalStateException("Custom error")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Custom error");
        }
    }

    @Nested
    @DisplayName("Side Effects on Errors")
    class SideEffectsOnErrors {

        @Test
        @DisplayName("onSuccess should not execute")
        void onSuccessShouldNotExecute() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());
            var executed = new AtomicBoolean(false);

            error.onSuccess(obj -> executed.set(true));

            assertThat(executed.get()).isFalse();
        }

        @Test
        @DisplayName("onError should execute")
        void onErrorShouldExecute() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());
            var executed = new AtomicBoolean(false);

            error.onError(e -> executed.set(true));

            assertThat(executed.get()).isTrue();
        }

        @Test
        @DisplayName("onError should receive error")
        void onErrorShouldReceiveError() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());
            ErrorResult[] captured = new ErrorResult[1];

            error.onError(e -> captured[0] = e);

            assertThat(captured[0]).isSameAs(error);
        }
    }

    @Nested
    @DisplayName("Fold and Recovery on Errors")
    class FoldAndRecoveryOnErrors {

        @Test
        @DisplayName("fold should apply error mapper")
        void foldShouldApplyErrorMapper() {
            var error = ValidationError.of(400, "Bad Request", "Invalid input", null, List.of());

            String folded = error.fold(obj -> "Success: " + obj, e -> "Error: " + e.detail());

            assertThat(folded).isEqualTo("Error: Invalid input");
        }

        @Test
        @DisplayName("recover should transform to success")
        void recoverShouldTransform() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<Object> recovered = error.recover(e -> "recovered value");

            assertThat(recovered).isInstanceOf(Success.class);
            assertThat(recovered.getValue()).isEqualTo("recovered value");
        }

        @Test
        @DisplayName("recoverWith should transform to new result")
        void recoverWithShouldTransform() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<Object> recovered = error.recoverWith(e -> new Success<>("recovered value"));

            assertThat(recovered).isInstanceOf(Success.class);
            assertThat(recovered.getValue()).isEqualTo("recovered value");
        }

        @Test
        @DisplayName("recoverWith can return another error")
        void recoverWithCanReturnError() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            Result<Object> recovered =
                    error.recoverWith(e -> NotFound.of("Not Found", "Transformed error"));

            assertThat(recovered).isInstanceOf(NotFound.class);
        }
    }

    @Nested
    @DisplayName("Conversions on Errors")
    class ConversionsOnErrors {

        @Test
        @DisplayName("toOptional should return empty")
        void toOptionalShouldReturnEmpty() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThat(error.toOptional()).isEmpty();
        }

        @Test
        @DisplayName("stream should return empty")
        void streamShouldReturnEmpty() {
            var error = ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            assertThat(error.stream()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Exception Conversion")
    class ExceptionConversion {

        @Test
        @DisplayName("toException should create ValidationException")
        void toExceptionShouldCreateValidationException() {
            var fieldErrors =
                    List.of(
                            ValidationError.FieldError.of(
                                    "email", "Invalid email", "EMAIL_FORMAT"));

            var error =
                    ValidationError.of(
                            400,
                            "Validation Failed",
                            "Request validation failed",
                            "/users/123",
                            fieldErrors);

            ApiException exception = error.toException();

            assertThat(exception).isInstanceOf(ValidationException.class);
            assertThat(exception.getMessage()).contains("Validation Failed");
            assertThat(exception.getError().status()).isEqualTo(400);
        }
    }

    @Nested
    @DisplayName("Pattern Matching")
    class PatternMatchingValidation {

        @Test
        @DisplayName("should work with switch expressions")
        void shouldWorkWithSwitch() {
            Result<Object> result =
                    ValidationError.of(400, "Bad Request", "Invalid", null, List.of());

            String output =
                    switch (result) {
                        case Success<?> s -> "Success: " + s.value();
                        case ValidationError e -> "Validation: " + e.detail();
                        case NotFound e -> "Not found: " + e.detail();
                        case ErrorResult e -> "Error: " + e.detail();
                    };

            assertThat(output).isEqualTo("Validation: Invalid");
        }

        @Test
        @DisplayName("should extract field errors in pattern matching")
        void shouldExtractFieldErrors() {
            var fieldErrors =
                    List.of(ValidationError.FieldError.of("email", "Invalid format", null));

            Result<Object> result =
                    ValidationError.of(400, "Bad Request", "Invalid", null, fieldErrors);

            String output =
                    switch (result) {
                        case ValidationError(
                                        var status,
                                        var title,
                                        var detail,
                                        var instance,
                                        var errors) ->
                                "Validation with " + errors.size() + " field errors";
                        case ErrorResult e -> "Other error";
                        case Success<?> s -> "Success";
                    };

            assertThat(output).isEqualTo("Validation with 1 field errors");
        }
    }
}
