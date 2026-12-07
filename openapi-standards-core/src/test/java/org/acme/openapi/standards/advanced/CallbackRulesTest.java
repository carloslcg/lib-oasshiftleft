package org.acme.openapi.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for callback schema validation rules.
 *
 * <p>Validates that callbacks (OpenAPI 3.0+) have proper schema definitions for request and
 * response bodies.
 *
 * @see org.acme.openapi.rules.CallbackRules
 * @see org.acme.openapi.checkers.CallbackChecker
 */
class CallbackRulesTest {

    // Rule: callbackSchemaValidation

    @Test
    void callbackSchemaValidation_withoutSchemas_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-violations.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("callbackSchemaValidation");
    }

    @Test
    void callbackSchemaValidation_withSchemas_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-valid.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate());
    }

    @Test
    void callbackSchemaValidation_shouldDetectMissingRequestBodySchema() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-violations.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("callbacks.onData")
                                        && v.location().contains("requestBody"));
    }

    @Test
    void callbackSchemaValidation_shouldDetectMissingResponseSchema() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-violations.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("callbacks.onEvent")
                                        && v.location().contains("responses"));
    }

    @Test
    void callbackSchemaValidation_shouldDetectMultipleMissingSchemas() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-violations.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("callbacks.onComplete"));
    }

    @Test
    void callbackSchemaValidation_shouldAllowReferencedSchemas() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-valid.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate());
    }

    @Test
    void callbackSchemaValidation_shouldAllowInlineSchemas() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-valid.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate());
    }

    @Test
    void callbackSchemaValidation_shouldAllowEndpointsWithoutCallbacks() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-valid.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate());
    }

    @Test
    void callbackSchemaValidation_shouldValidateAllResponseCodes() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-violations.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        // Should detect missing schemas in both 200, 500 responses
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("responses['200']"))
                .anyMatch(v -> v.location().contains("responses['500']"));
    }

    // Violation Details

    @Test
    void callbackRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/callback-violations.yaml")
                                        .checkCallback()
                                        .callbackSchemaValidation()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(
                        violation -> {
                            assertThat(violation.ruleName()).isNotBlank();
                            assertThat(violation.ruleDescription()).isNotBlank();
                            assertThat(violation.location()).contains("callbacks");
                            assertThat(violation.suggestion()).isNotBlank();
                        });
    }
}
