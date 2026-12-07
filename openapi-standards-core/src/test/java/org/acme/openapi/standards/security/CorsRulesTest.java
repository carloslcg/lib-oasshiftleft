package org.acme.openapi.standards.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for CORS (Cross-Origin Resource Sharing) security validation rules.
 *
 * <p>Validates that APIs follow CORS security best practices to prevent vulnerabilities related to
 * cross-origin access control.
 *
 * @see org.acme.openapi.rules.CorsRules
 * @see org.acme.openapi.checkers.CorsChecker
 */
class CorsRulesTest {

    // Rule: noWildcardOriginWithCredentials

    @Test
    void noWildcardOriginWithCredentials_withWildcardAndCredentials_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-violations.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("noWildcardOriginWithCredentials");
    }

    @Test
    void noWildcardOriginWithCredentials_withSafeConfiguration_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-valid.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate());
    }

    @Test
    void noWildcardOriginWithCredentials_shouldDetectGetViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-violations.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/unsafe-wildcard"));
    }

    @Test
    void noWildcardOriginWithCredentials_shouldDetectPostViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-violations.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/unsafe-post"));
    }

    @Test
    void noWildcardOriginWithCredentials_shouldDetectOptionsPreflightViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-violations.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/unsafe-preflight"));
    }

    @Test
    void noWildcardOriginWithCredentials_shouldAllowExplicitOriginWithCredentials() {
        // Explicit origins with credentials are safe
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-valid.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate());
    }

    @Test
    void noWildcardOriginWithCredentials_shouldAllowWildcardWithoutCredentials() {
        // Wildcard without credentials is acceptable
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-valid.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate());
    }

    @Test
    void noWildcardOriginWithCredentials_shouldAllowNoCorsHeaders() {
        // No CORS headers is acceptable (internal APIs)
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-valid.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate());
    }

    // Violation Details

    @Test
    void corsRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/cors-violations.yaml")
                                        .checkCors()
                                        .noWildcardOriginWithCredentials()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(
                        violation -> {
                            assertThat(violation.ruleName()).isNotBlank();
                            assertThat(violation.ruleDescription()).isNotBlank();
                            assertThat(violation.location()).startsWith("paths.");
                            assertThat(violation.suggestion()).isNotBlank();
                            assertThat(violation.actualValue())
                                    .contains("Access-Control-Allow-Origin");
                        });
    }
}
