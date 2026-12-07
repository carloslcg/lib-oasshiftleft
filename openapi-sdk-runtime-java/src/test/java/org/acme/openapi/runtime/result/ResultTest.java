package org.acme.openapi.runtime.result;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.acme.openapi.runtime.RateLimitInfo;
import org.acme.openapi.runtime.exceptions.*;
import org.junit.jupiter.api.Test;

class ResultTest {

    @Test
    void shouldCreateSuccess() {
        Result<String> result = new Success<>("data");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.isError()).isFalse();
        assertThat(result.getValue()).isEqualTo("data");
        assertThat(result.stream()).containsExactly("data");
    }

    @Test
    void shouldCreateValidationError() {
        ValidationError.FieldError fe = ValidationError.FieldError.of("field", "message", "code");
        assertThat(fe.field()).isEqualTo("field");
        assertThat(fe.message()).isEqualTo("message");
        assertThat(fe.code()).isPresent().contains("code");

        ValidationError error =
                ValidationError.of(
                        400,
                        "Invalid data",
                        "The provided data is invalid",
                        "/users/1",
                        List.of(fe));

        assertThat(error.isSuccess()).isFalse();
        assertThat(error.isError()).isTrue();
        assertThat(error.statusCode()).isEqualTo(400);
        assertThat(error.detail()).isEqualTo("The provided data is invalid");
        assertThat(error.instance()).isPresent().contains("/users/1");
        assertThat(error.fieldErrors()).hasSize(1);
        assertThat(error.stream()).isEmpty();

        // Test shorter factories
        ValidationError error2 = ValidationError.of(400, "Title", "Detail", List.of());
        assertThat(error2.statusCode()).isEqualTo(400);

        ValidationError error3 = ValidationError.of(400, "Title", "Detail", List.of());
        assertThat(error3.statusCode()).isEqualTo(400);

        assertThat(error.toString()).contains("ValidationError");
    }

    @Test
    void shouldCreateNotFound() {
        NotFound error = NotFound.of("Not Found", "User not found", "/users/123");
        assertThat(error.isSuccess()).isFalse();
        assertThat(error.statusCode()).isEqualTo(404);
        assertThat(error.detail()).isEqualTo("User not found");
        assertThat(error.instance()).isPresent().contains("/users/123");

        // Test 2-arg factory
        NotFound error2 = NotFound.of("Not Found", "Detail");
        assertThat(error2.instance()).isEmpty();
        assertThat(error2.toException()).isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldCreateServerError() {
        ServerError error = ServerError.of(500, "Internal Error", "Unexpected error", "trace-id");
        assertThat(error.isSuccess()).isFalse();
        assertThat(error.statusCode()).isEqualTo(500);
        assertThat(error.instance()).isPresent().contains("trace-id");

        // Test 3-arg factory
        ServerError error2 = ServerError.of(503, "Unavailable", "Detail");
        assertThat(error2.statusCode()).isEqualTo(503);
        assertThat(error2.toException()).isInstanceOf(ServerErrorException.class);
    }

    @Test
    void shouldCreateAuthenticationError() {
        AuthenticationError error =
                AuthenticationError.of("Unauthorized", "Invalid token", "/login");
        assertThat(error.isSuccess()).isFalse();
        assertThat(error.statusCode()).isEqualTo(401);
        assertThat(error.instance()).isPresent().contains("/login");

        // Test 2-arg factory
        AuthenticationError error2 = AuthenticationError.of("Unauthorized", "Detail");
        assertThat(error2.instance()).isEmpty();
        assertThat(error2.toException()).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void shouldCreateAuthorizationError() {
        AuthorizationError error =
                AuthorizationError.of("Forbidden", "Insufficient permissions", "/admin");
        assertThat(error.isSuccess()).isFalse();
        assertThat(error.statusCode()).isEqualTo(403);
        assertThat(error.instance()).isPresent().contains("/admin");

        // Test 2-arg factory
        AuthorizationError error2 = AuthorizationError.of("Forbidden", "Detail");
        assertThat(error2.instance()).isEmpty();
        assertThat(error2.toException()).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void shouldCreateRateLimitExceeded() {
        RateLimitInfo info = RateLimitInfo.empty();
        RateLimitExceeded error =
                RateLimitExceeded.of("Too Many Requests", "Rate limit exceeded", info);
        assertThat(error.isSuccess()).isFalse();
        assertThat(error.statusCode()).isEqualTo(429);
        assertThat(error.rateLimitInfo()).isSameAs(info);
        assertThat(error.toException()).isInstanceOf(RateLimitExceededException.class);

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () ->
                                new RateLimitExceeded(
                                        500, "T", "D", java.util.Optional.empty(), info))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldCreateClientError() {
        ClientError error = ClientError.of(400, "Client Error", "Generic client error", "/api");
        assertThat(error.isSuccess()).isFalse();
        assertThat(error.statusCode()).isEqualTo(400);
        assertThat(error.instance()).isPresent().contains("/api");

        // Test 3-arg factory
        ClientError error2 = ClientError.of(404, "Not Found", "Detail");
        assertThat(error2.statusCode()).isEqualTo(404);
        assertThat(error2.instance()).isEmpty();

        assertThat(error.toException()).isInstanceOf(ApiException.class);
    }

    @Test
    void shouldTestRemainingToException() {
        assertThat(ValidationError.of(400, "T", "D", null, List.of()).toException())
                .isInstanceOf(ValidationException.class);
        assertThat(NotFound.of("T", "D").toException()).isInstanceOf(NotFoundException.class);
        assertThat(ServerError.of(500, "T", "D").toException())
                .isInstanceOf(ServerErrorException.class);
        assertThat(AuthenticationError.of("T", "D").toException())
                .isInstanceOf(AuthenticationException.class);
        assertThat(AuthorizationError.of("T", "D").toException())
                .isInstanceOf(AuthorizationException.class);
    }

    @Test
    void shouldTestRecordMethods() {
        NotFound e1 = NotFound.of("T", "D", "/i");
        NotFound e2 = NotFound.of("T", "D", "/i");
        NotFound e3 = NotFound.of("T", "X");

        assertThat(e1).isEqualTo(e2).isNotEqualTo(e3);
        assertThat(e1.hashCode()).isEqualTo(e2.hashCode());
        assertThat(e1.toString()).contains("NotFound").contains("statusCode=404");
        assertThat(e1.title()).isEqualTo("T");
        assertThat(e1.detail()).isEqualTo("D");
        assertThat(e1.instance()).isPresent().contains("/i");

        // Explicitly call all components for other records to ensure 100%
        ServerError se = ServerError.of(500, "T", "D", "inst");
        assertThat(se.statusCode()).isEqualTo(500);
        assertThat(se.title()).isEqualTo("T");
        assertThat(se.detail()).isEqualTo("D");
        assertThat(se.instance()).contains("inst");

        AuthenticationError ae = AuthenticationError.of("T", "D", "inst");
        assertThat(ae.statusCode()).isEqualTo(401);
        assertThat(ae.title()).isEqualTo("T");
        assertThat(ae.detail()).isEqualTo("D");
        assertThat(ae.instance()).contains("inst");

        AuthorizationError aze = AuthorizationError.of("T", "D", "inst");
        assertThat(aze.statusCode()).isEqualTo(403);
        assertThat(aze.title()).isEqualTo("T");
        assertThat(aze.detail()).isEqualTo("D");
        assertThat(aze.instance()).contains("inst");

        ClientError ce = ClientError.of(400, "T", "D", "inst");
        assertThat(ce.statusCode()).isEqualTo(400);
        assertThat(ce.title()).isEqualTo("T");
        assertThat(ce.detail()).isEqualTo("D");
        assertThat(ce.instance()).contains("inst");

        Success<String> s1 = new Success<>("V");
        assertThat(s1.value()).isEqualTo("V");
    }
}
