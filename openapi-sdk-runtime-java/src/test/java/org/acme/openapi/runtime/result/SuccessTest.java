package org.acme.openapi.runtime.result;

import static org.assertj.core.api.Assertions.*;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Success Result Type Tests")
class SuccessTest implements WithAssertions {

    @Nested
    @DisplayName("Construction")
    class Construction {

        @Test
        @DisplayName("should create success with non-null value")
        void shouldCreateSuccessWithValue() {
            var result = new Success<>("test");

            assertThat(result.value()).isEqualTo("test");
            assertThat(result.isSuccess()).isTrue();
            assertThat(result.isError()).isFalse();
        }

        @Test
        @DisplayName("should allow null value (for Void results)")
        void shouldAllowNullValue() {
            var result = new Success<Void>(null);

            assertThat(result.value()).isNull();
            assertThat(result.isSuccess()).isTrue();
        }
    }

    @Nested
    @DisplayName("Value Access")
    class ValueAccess {

        @Test
        @DisplayName("getValue should return the value")
        void getValueShouldReturnValue() {
            var result = new Success<>(42);

            assertThat(result.getValue()).isEqualTo(42);
        }

        @Test
        @DisplayName("getError should throw IllegalStateException")
        void getErrorShouldThrow() {
            var result = new Success<>("value");

            assertThatThrownBy(result::getError)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Success result has no error");
        }
    }

    @Nested
    @DisplayName("Functional Operations")
    class FunctionalOperations {

        @Test
        @DisplayName("map should transform success value")
        void mapShouldTransformValue() {
            var result = new Success<>(5);

            Result<Integer> mapped = result.map(x -> x * 2);

            assertThat(mapped).isInstanceOf(Success.class);
            assertThat(mapped.getValue()).isEqualTo(10);
        }

        @Test
        @DisplayName("map should reject null mapper")
        void mapShouldRejectNullMapper() {
            var result = new Success<>(5);

            assertThatThrownBy(() -> result.map(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("mapper cannot be null");
        }

        @Test
        @DisplayName("flatMap should chain successful operations")
        void flatMapShouldChain() {
            var result = new Success<>(5);

            Result<String> mapped = result.flatMap(x -> new Success<>("Value: " + x));

            assertThat(mapped).isInstanceOf(Success.class);
            assertThat(mapped.getValue()).isEqualTo("Value: 5");
        }

        @Test
        @DisplayName("flatMap should propagate errors")
        void flatMapShouldPropagateErrors() {
            var result = new Success<>(5);

            Result<Object> mapped =
                    result.flatMap(x -> NotFound.of("Not Found", "Resource not found"));

            assertThat(mapped).isInstanceOf(NotFound.class);
        }

        @Test
        @DisplayName("flatMap should reject null mapper")
        void flatMapShouldRejectNullMapper() {
            var result = new Success<>(5);

            assertThatThrownBy(() -> result.flatMap(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("mapper cannot be null");
        }

        @Test
        @DisplayName("mapError should not transform success")
        void mapErrorShouldNotTransform() {
            var result = new Success<>("original");

            Result<String> mapped =
                    result.mapError(
                            error -> ClientError.of(400, "Changed", "Changed detail", null));

            assertThat(mapped).isSameAs(result);
            assertThat(mapped.getValue()).isEqualTo("original");
        }
    }

    @Nested
    @DisplayName("Filter Operations")
    class FilterOperations {

        @Test
        @DisplayName("filter should pass when predicate is true")
        void filterShouldPass() {
            var result = new Success<>(10);

            Result<Integer> filtered =
                    result.filter(
                            x -> x > 5,
                            () -> ClientError.of(400, "Failed", "Value too small", null));

            assertThat(filtered).isInstanceOf(Success.class);
            assertThat(filtered.getValue()).isEqualTo(10);
        }

        @Test
        @DisplayName("filter should fail when predicate is false")
        void filterShouldFail() {
            var result = new Success<>(3);

            Result<Integer> filtered =
                    result.filter(
                            x -> x > 5,
                            () -> ClientError.of(400, "Failed", "Value too small", null));

            assertThat(filtered).isInstanceOf(ClientError.class);
        }

        @Test
        @DisplayName("filter should reject null predicate")
        void filterShouldRejectNullPredicate() {
            var result = new Success<>(5);

            assertThatThrownBy(
                            () ->
                                    result.filter(
                                            null,
                                            () ->
                                                    ClientError.of(
                                                            400,
                                                            "Failed",
                                                            "Value too small",
                                                            null)))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("predicate cannot be null");
        }

        @Test
        @DisplayName("filter should reject null error supplier")
        void filterShouldRejectNullErrorSupplier() {
            var result = new Success<>(5);

            assertThatThrownBy(() -> result.filter(x -> x > 0, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("errorSupplier cannot be null");
        }
    }

    @Nested
    @DisplayName("Terminal Operations")
    class TerminalOperations {

        @Test
        @DisplayName("orElse should return value")
        void orElseShouldReturnValue() {
            var result = new Success<>("success");

            assertThat(result.orElse("default")).isEqualTo("success");
        }

        @Test
        @DisplayName("orElseGet should return value")
        void orElseGetShouldReturnValue() {
            var result = new Success<>("success");

            assertThat(result.orElseGet(() -> "default")).isEqualTo("success");
        }

        @Test
        @DisplayName("orElseGet should reject null supplier")
        void orElseGetShouldRejectNullSupplier() {
            var result = new Success<>("success");

            assertThatThrownBy(() -> result.orElseGet(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("supplier cannot be null");
        }

        @Test
        @DisplayName("orElseThrow should return value")
        void orElseThrowShouldReturnValue() {
            var result = new Success<>("success");

            assertThat(result.orElseThrow()).isEqualTo("success");
        }

        @Test
        @DisplayName("orElseThrow with supplier should return value")
        void orElseThrowWithSupplierShouldReturnValue() {
            var result = new Success<>("success");

            assertThatCode(() -> result.orElseThrow(() -> new RuntimeException("Should not throw")))
                    .doesNotThrowAnyException();
            assertThat(result.orElseThrow(() -> new RuntimeException())).isEqualTo("success");
        }

        @Test
        @DisplayName("orElseThrow should reject null exception supplier")
        void orElseThrowShouldRejectNullSupplier() {
            var result = new Success<>("success");

            assertThatThrownBy(() -> result.orElseThrow(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("exceptionSupplier cannot be null");
        }
    }

    @Nested
    @DisplayName("Side Effects")
    class SideEffects {

        @Test
        @DisplayName("onSuccess should execute action")
        void onSuccessShouldExecute() {
            var result = new Success<>("test");
            var executed = new AtomicBoolean(false);

            result.onSuccess(val -> executed.set(true));

            assertThat(executed.get()).isTrue();
        }

        @Test
        @DisplayName("onSuccess should receive value")
        void onSuccessShouldReceiveValue() {
            var result = new Success<>("test");
            var captured = new String[1];

            result.onSuccess(val -> captured[0] = val);

            assertThat(captured[0]).isEqualTo("test");
        }

        @Test
        @DisplayName("onSuccess should return this for chaining")
        void onSuccessShouldReturnThis() {
            var result = new Success<>("test");

            Result<String> returned = result.onSuccess(val -> {});

            assertThat(returned).isSameAs(result);
        }

        @Test
        @DisplayName("onSuccess should reject null action")
        void onSuccessShouldRejectNullAction() {
            var result = new Success<>("test");

            assertThatThrownBy(() -> result.onSuccess(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("action cannot be null");
        }

        @Test
        @DisplayName("onError should not execute action")
        void onErrorShouldNotExecute() {
            var result = new Success<>("test");
            var executed = new AtomicBoolean(false);

            result.onError(error -> executed.set(true));

            assertThat(executed.get()).isFalse();
        }

        @Test
        @DisplayName("onError should reject null action")
        void onErrorShouldRejectNullAction() {
            var result = new Success<>("test");

            assertThatThrownBy(() -> result.onError(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("action cannot be null");
        }
    }

    @Nested
    @DisplayName("Fold and Recovery")
    class FoldAndRecovery {

        @Test
        @DisplayName("fold should apply success mapper")
        void foldShouldApplySuccessMapper() {
            var result = new Success<>(5);

            String folded = result.fold(x -> "Success: " + x, error -> "Error: " + error.detail());

            assertThat(folded).isEqualTo("Success: 5");
        }

        @Test
        @DisplayName("fold should reject null mappers")
        void foldShouldRejectNullMappers() {
            var result = new Success<>(5);

            assertThatThrownBy(() -> result.fold(null, error -> "error"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("successMapper cannot be null");

            assertThatThrownBy(() -> result.fold(x -> "success", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("errorMapper cannot be null");
        }

        @Test
        @DisplayName("recover should not transform success")
        void recoverShouldNotTransform() {
            var result = new Success<>("original");

            Result<String> recovered = result.recover(error -> "recovered");

            assertThat(recovered).isSameAs(result);
            assertThat(recovered.getValue()).isEqualTo("original");
        }

        @Test
        @DisplayName("recover should reject null function")
        void recoverShouldRejectNullFunction() {
            var result = new Success<>("original");

            assertThatThrownBy(() -> result.recover(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("recoveryFunction cannot be null");
        }

        @Test
        @DisplayName("recoverWith should not transform success")
        void recoverWithShouldNotTransform() {
            var result = new Success<>("original");

            Result<String> recovered = result.recoverWith(error -> new Success<>("recovered"));

            assertThat(recovered).isSameAs(result);
            assertThat(recovered.getValue()).isEqualTo("original");
        }

        @Test
        @DisplayName("recoverWith should reject null function")
        void recoverWithShouldRejectNullFunction() {
            var result = new Success<>("original");

            assertThatThrownBy(() -> result.recoverWith(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("recoveryFunction cannot be null");
        }
    }

    @Nested
    @DisplayName("Conversions")
    class Conversions {

        @Test
        @DisplayName("toOptional should return Optional with value")
        void toOptionalShouldReturnValue() {
            var result = new Success<>("test");

            Optional<String> optional = result.toOptional();

            assertThat(optional).isPresent().contains("test");
        }

        @Test
        @DisplayName("stream should return Stream with value")
        void streamShouldReturnValue() {
            var result = new Success<>("test");

            Stream<String> stream = result.stream();

            assertThat(stream).containsExactly("test");
        }
    }

    @Nested
    @DisplayName("Pattern Matching")
    class PatternMatching {

        @Test
        @DisplayName("should work with switch expressions and instanceof")
        void shouldWorkWithInstanceOf() {
            Result<String> result = new Success<>("value");

            String output;
            if (result instanceof Success<?> s) {
                output = "Success: " + s.value();
            } else if (result.isError()) {
                output = "Error: " + result.getError().detail();
            } else {
                output = "Unknown";
            }

            assertThat(output).isEqualTo("Success: value");
        }
    }
}
