package org.acme.openapi.runtime.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.acme.openapi.runtime.RateLimitInfo;
import org.junit.jupiter.api.Test;

class ApiExceptionTest {

    private final ApiError baseError = ApiError.of(400, "Base", "Error", null, List.of());
    private final RuntimeException cause = new RuntimeException("cause");

    @Test
    void shouldCreateAuthenticationException() {
        AuthenticationException ex1 = new AuthenticationException("Title", "Detail");
        assertThat(ex1.getStatusCode()).isEqualTo(401);

        AuthenticationException ex2 = new AuthenticationException(baseError);
        assertThat(ex2.getStatusCode()).isEqualTo(400);

        AuthenticationException ex3 = new AuthenticationException(baseError, cause);
        assertThat(ex3.getCause()).isEqualTo(cause);
    }

    @Test
    void shouldCreateAuthorizationException() {
        AuthorizationException ex1 = new AuthorizationException("Title", "Detail");
        assertThat(ex1.getStatusCode()).isEqualTo(403);

        AuthorizationException ex2 = new AuthorizationException(baseError);
        assertThat(ex2.getStatusCode()).isEqualTo(400);

        AuthorizationException ex3 = new AuthorizationException(baseError, cause);
        assertThat(ex3.getCause()).isEqualTo(cause);
    }

    @Test
    void shouldCreateNotFoundException() {
        NotFoundException ex1 = new NotFoundException("Title", "Detail");
        assertThat(ex1.getStatusCode()).isEqualTo(404);

        NotFoundException ex2 = new NotFoundException(baseError);
        assertThat(ex2.getStatusCode()).isEqualTo(400);

        NotFoundException ex3 = new NotFoundException(baseError, cause);
        assertThat(ex3.getCause()).isEqualTo(cause);
    }

    @Test
    void shouldCreateRateLimitExceededException() {
        RateLimitInfo info = RateLimitInfo.empty();

        RateLimitExceededException ex1 = new RateLimitExceededException("Title", "Detail", info);
        assertThat(ex1.getStatusCode()).isEqualTo(429);

        RateLimitExceededException ex2 = new RateLimitExceededException(baseError, info);
        assertThat(ex2.getStatusCode()).isEqualTo(400);

        RateLimitExceededException ex3 = new RateLimitExceededException(baseError, info, cause);
        assertThat(ex3.getCause()).isEqualTo(cause);
        assertThat(ex3.getRateLimitInfo()).isSameAs(info);
    }

    @Test
    void shouldCreateServerErrorException() {
        ServerErrorException ex1 = new ServerErrorException(503, "Unavailable", "Try later");
        assertThat(ex1.getStatusCode()).isEqualTo(503);
        assertThat(ex1.isServiceUnavailable()).isTrue();
        assertThat(ex1.hasRetryTiming()).isFalse();

        ServerErrorException ex2 = new ServerErrorException(baseError, 30);
        assertThat(ex2.hasRetryTiming()).isTrue();
        assertThat(ex2.getRetryAfter()).isPresent().contains(java.time.Duration.ofSeconds(30));

        ServerErrorException ex3 = new ServerErrorException(baseError, null, cause);
        assertThat(ex3.getCause()).isEqualTo(cause);
        assertThat(ex3.hasRetryTiming()).isFalse();
    }

    @Test
    void shouldCreateValidationException() {
        ValidationException ex1 = new ValidationException(422, "Title", "Detail");
        assertThat(ex1.getStatusCode()).isEqualTo(422);

        ValidationException ex2 = new ValidationException(baseError);
        assertThat(ex2.getStatusCode()).isEqualTo(400);

        ValidationException ex3 = new ValidationException(baseError, cause);
        assertThat(ex3.getCause()).isEqualTo(cause);
    }

    @Test
    void shouldTestApiExceptionBaseMethods() {
        ApiException ex = new ApiException(baseError, cause);
        assertThat(ex.getError()).isSameAs(baseError);
        assertThat(ex.getTitle()).isEqualTo("Base");
        assertThat(ex.getDetail()).isEqualTo("Error");
        assertThat(ex.getStatusCode()).isEqualTo(400);
        assertThat(ex.getInstance()).isEmpty();
        assertThat(ex.getFieldErrors()).isEmpty();
    }
}
