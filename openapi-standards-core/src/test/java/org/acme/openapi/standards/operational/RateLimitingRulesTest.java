package org.acme.openapi.standards.operational;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for rate limiting standards validation rules.
 *
 * <p>Validates that APIs follow rate limiting best practices: rate limit header disclosure and
 * proper 429 status code usage for rate limit exceeded scenarios.
 *
 * @see org.acme.openapi.rules.RateLimitingRules
 * @see org.acme.openapi.checkers.RateLimitingChecker
 */
class RateLimitingRulesTest {

    // Rule: includesRateLimitHeaders

    @Test
    void includesRateLimitHeaders_withoutHeaders_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .includesRateLimitHeaders()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("includesRateLimitHeaders");
    }

    @Test
    void includesRateLimitHeaders_withHeaders_shouldPass() {
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/rate-limiting-valid.yaml")
                                .checkRateLimiting()
                                .includesRateLimitHeaders()
                                .validate());
    }

    @Test
    void includesRateLimitHeaders_shouldDetectMissingHeaders() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .includesRateLimitHeaders()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/no-headers"));
    }

    // Rule: uses429OnExceeded

    @Test
    void uses429OnExceeded_without429Response_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .uses429OnExceeded()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("uses429OnExceeded");
    }

    @Test
    void uses429OnExceeded_with429Response_shouldPass() {
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/rate-limiting-valid.yaml")
                                .checkRateLimiting()
                                .uses429OnExceeded()
                                .validate());
    }

    @Test
    void uses429OnExceeded_shouldDetectMissing429() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .uses429OnExceeded()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).anyMatch(v -> v.location().contains("/v1/no-429"));
    }

    @Test
    void uses429OnExceeded_shouldDetectMissingRetryAfter() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .uses429OnExceeded()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/429-no-retry-after"));
    }

    // Integration Tests

    @Test
    void allRateLimitingRules_onViolations_shouldDetectAll() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .includesRateLimitHeaders()
                                        .checkRateLimiting()
                                        .uses429OnExceeded()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(2);

        var ruleNames = exception.getViolations().stream().map(v -> v.ruleName()).toList();
        assertThat(ruleNames).contains("includesRateLimitHeaders");
        assertThat(ruleNames).contains("uses429OnExceeded");
    }

    @Test
    void allRateLimitingRules_onValidSpec_shouldPass() {
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/rate-limiting-valid.yaml")
                                .checkRateLimiting()
                                .includesRateLimitHeaders()
                                .checkRateLimiting()
                                .uses429OnExceeded()
                                .validate());
    }

    // Violation Details

    @Test
    void rateLimitingRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/rate-limiting-violations.yaml")
                                        .checkRateLimiting()
                                        .uses429OnExceeded()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(violation -> {
                    assertThat(violation.ruleName()).isNotBlank();
                    assertThat(violation.ruleDescription()).isNotBlank();
                    assertThat(violation.location()).startsWith("paths.");
                    assertThat(violation.suggestion()).isNotBlank();
                });
    }

    @Test
    void includesRateLimitHeaders_withStandardIetfRateLimitHeaders_shouldPass() {
        var op =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new ApiResponse()
                                                        .description("OK")
                                                        .addHeaderObject(
                                                                "RateLimit-Limit", new Header())
                                                        .addHeaderObject(
                                                                "RateLimit-Remaining", new Header())
                                                        .addHeaderObject(
                                                                "RateLimit-Reset", new Header())));
        var spec =
                new OpenAPI().paths(new Paths().addPathItem("/v1/items", new PathItem().get(op)));

        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(spec)
                                .checkRateLimiting()
                                .includesRateLimitHeaders()
                                .validate());

        var opWithUnrelatedHeader =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new ApiResponse()
                                                        .description("OK")
                                                        .addHeaderObject(
                                                                "X-Request-Id", new Header())));
        var specWithUnrelatedHeader =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/items",
                                                new PathItem().get(opWithUnrelatedHeader)));
        assertThat(
                        OpenApiStandards.from(specWithUnrelatedHeader)
                                .checkRateLimiting()
                                .includesRateLimitHeaders()
                                .getViolations())
                .hasSize(1);
    }
}
