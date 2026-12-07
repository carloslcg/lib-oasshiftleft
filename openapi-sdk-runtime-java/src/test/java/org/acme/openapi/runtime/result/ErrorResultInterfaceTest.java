package org.acme.openapi.runtime.result;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.acme.openapi.runtime.RateLimitInfo;
import org.acme.openapi.runtime.exceptions.ApiException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ErrorResultInterfaceTest {

    static Stream<Result<Object>> errorResults() {
        return Stream.of(
                AuthenticationError.of("Title", "Detail"),
                AuthorizationError.of("Title", "Detail"),
                NotFound.of("Title", "Detail"),
                ServerError.of(500, "Title", "Detail"),
                ClientError.of(400, "Title", "Detail"),
                RateLimitExceeded.of("Title", "Detail", RateLimitInfo.empty()),
                ValidationError.of(400, "Title", "Detail", List.of()));
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestIsSuccessAndGet(Result<Object> result) {
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.isError()).isTrue();
        assertThatThrownBy(result::getValue)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Error result has no value");
        assertThat(result.getError()).isSameAs(result);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestMapAndFlatMap(Result<Object> result) {
        assertThat(result.map(v -> "mapped")).isSameAs(result);
        assertThat(result.flatMap(v -> new Success<>("flat"))).isSameAs(result);
        assertThatThrownBy(() -> result.map(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> result.flatMap(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestMapError(Result<Object> result) {
        ErrorResult newError = NotFound.of("New", "Error");
        assertThat(result.mapError(e -> newError)).isSameAs(newError);
        assertThatThrownBy(() -> result.mapError(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestFilter(Result<Object> result) {
        assertThat(result.filter(v -> true, () -> NotFound.of("T", "D"))).isSameAs(result);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestOrElse(Result<Object> result) {
        assertThat(result.orElse("default")).isEqualTo("default");
        assertThat(result.orElseGet(() -> "supplied")).isEqualTo("supplied");
        assertThatThrownBy(() -> result.orElseGet(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestOrElseThrow(Result<Object> result) {
        assertThatThrownBy(result::orElseThrow).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> result.orElseThrow(() -> new IllegalArgumentException("test")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("test");
        assertThatThrownBy(() -> result.orElseThrow(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestOnSuccessAndOnError(Result<Object> result) {
        java.util.concurrent.atomic.AtomicBoolean errorCalled =
                new java.util.concurrent.atomic.AtomicBoolean(false);

        assertThat(result.onSuccess(v -> {})).isSameAs(result);
        assertThat(result.onError(e -> errorCalled.set(true))).isSameAs(result);
        assertThat(errorCalled.get()).isTrue();

        assertThatThrownBy(() -> result.onSuccess(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> result.onError(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestFold(Result<Object> result) {
        String folded = result.fold(v -> "success", e -> "error");
        assertThat(folded).isEqualTo("error");

        assertThatThrownBy(() -> result.fold(null, e -> "error"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> result.fold(v -> "success", null))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestRecover(Result<Object> result) {
        Result<Object> recovered = result.recover(e -> "recovered");
        assertThat(recovered.isSuccess()).isTrue();
        assertThat(recovered.getValue()).isEqualTo("recovered");

        Result<Object> recoveredWith = result.recoverWith(e -> new Success<>("recovered-with"));
        assertThat(recoveredWith.isSuccess()).isTrue();
        assertThat(recoveredWith.getValue()).isEqualTo("recovered-with");

        assertThatThrownBy(() -> result.recover(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> result.recoverWith(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestOptionalsAndStreams(Result<Object> result) {
        assertThat(result.toOptional()).isEmpty();
        assertThat(result.stream()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("errorResults")
    void shouldTestConstructorValidations(Result<Object> result) {
        // Quick validation checks on AuthenticationError as an example
        if (result instanceof AuthenticationError) {
            assertThatThrownBy(() -> new AuthenticationError(400, "T", "D", Optional.empty()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new AuthenticationError(401, null, "D", Optional.empty()))
                    .isInstanceOf(NullPointerException.class);
        }
        if (result instanceof AuthorizationError) {
            assertThatThrownBy(() -> new AuthorizationError(400, "T", "D", Optional.empty()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        if (result instanceof NotFound) {
            assertThatThrownBy(() -> new NotFound(400, "T", "D", Optional.empty()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
