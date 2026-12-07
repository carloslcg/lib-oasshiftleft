package org.acme.openapi.standards.operational;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for HTTP status code usage validation rules.
 *
 * <p>Validates proper use of HTTP status codes, particularly for rate limiting (429) and service
 * unavailability (503), ensuring Retry-After headers are included.
 *
 * @see org.acme.openapi.rules.StatusCodeRules
 * @see org.acme.openapi.checkers.StatusCodeChecker
 */
class StatusCodeStandardsTest {

    // Rule: rateLimitMustIncludeRetryAfter

    @Test
    void rateLimitMustIncludeRetryAfter_when429WithoutRetryAfter_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/status-code-violations.yaml")
                                        .checkStatusCodes()
                                        .rateLimitMustIncludeRetryAfter()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("rateLimitMustIncludeRetryAfter");
    }

    @Test
    void rateLimitMustIncludeRetryAfter_with429AndRetryAfter_shouldPass() {
        // 429 responses with Retry-After header should pass
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkStatusCodes()
                .rateLimitMustIncludeRetryAfter()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: serviceUnavailableMustIncludeRetryAfter

    @Test
    void serviceUnavailableMustIncludeRetryAfter_when503WithoutRetryAfter_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/status-code-violations.yaml")
                                        .checkStatusCodes()
                                        .serviceUnavailableMustIncludeRetryAfter()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("serviceUnavailableMustIncludeRetryAfter");
    }

    @Test
    void serviceUnavailableMustIncludeRetryAfter_with503AndRetryAfter_shouldPass() {
        // 503 responses with Retry-After header should pass
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkStatusCodes()
                .serviceUnavailableMustIncludeRetryAfter()
                .validate();

        // No exception thrown = test passes
    }
}
