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
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/status-code-violations.yaml")
                                        .checkStatusCodes()
                                        .rateLimitMustIncludeRetryAfter()
                                        .validate());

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
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/status-code-violations.yaml")
                                        .checkStatusCodes()
                                        .serviceUnavailableMustIncludeRetryAfter()
                                        .validate());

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

    @Test
    void successResponsesMustUse2xx_whenOperationHasOnlyNon2xxResponses_shouldReportViolation() {
        var spec = new io.swagger.v3.oas.models.OpenAPI();
        var paths = new io.swagger.v3.oas.models.Paths();
        var op =
                new io.swagger.v3.oas.models.Operation()
                        .responses(
                                new io.swagger.v3.oas.models.responses.ApiResponses()
                                        .addApiResponse(
                                                "302",
                                                new io.swagger.v3.oas.models.responses.ApiResponse()
                                                        .description("Redirect"))
                                        .addApiResponse(
                                                "400",
                                                new io.swagger.v3.oas.models.responses.ApiResponse()
                                                        .description("Bad request")));
        paths.addPathItem("/v1/items", new io.swagger.v3.oas.models.PathItem().get(op));
        spec.setPaths(paths);

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkStatusCodes()
                                        .successResponsesMustUse2xx()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("ruleName")
                .containsExactly("successResponsesMustUse2xx");
    }

    @Test
    void successResponsesMustUse2xx_whenOperationsDefine2xxResponses_shouldPass() {
        OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                .checkStatusCodes()
                .successResponsesMustUse2xx()
                .validate();
    }
}
