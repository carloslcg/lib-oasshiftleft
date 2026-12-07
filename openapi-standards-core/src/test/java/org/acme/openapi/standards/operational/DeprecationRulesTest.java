package org.acme.openapi.standards.operational;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for API deprecation and lifecycle management validation rules.
 *
 * <p>Validates that APIs follow deprecation best practices: Sunset headers, Deprecation headers,
 * and migration guidance for deprecated operations.
 *
 * @see org.acme.openapi.rules.DeprecationRules
 * @see org.acme.openapi.checkers.DeprecationChecker
 */
class DeprecationRulesTest {

    // Rule: deprecatedOperationsMustHaveSunsetHeader

    @Test
    void deprecatedOperationsMustHaveSunsetHeader_withoutSunset_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("deprecatedOperationsMustHaveSunsetHeader");
    }

    @Test
    void deprecatedOperationsMustHaveSunsetHeader_withSunset_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/deprecation-valid.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .validate());
    }

    @Test
    void deprecatedOperationsMustHaveSunsetHeader_shouldDetectGetViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/legacy/users"));
    }

    @Test
    void deprecatedOperationsMustHaveSunsetHeader_shouldDetectMultipleMethods() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        var violations = exception.getViolations();
        assertThat(violations).anyMatch(v -> v.location().contains("get"));
        assertThat(violations).anyMatch(v -> v.location().contains("put"));
        assertThat(violations).anyMatch(v -> v.location().contains("delete"));
    }

    // Rule: deprecationHeaderIncluded

    @Test
    void deprecationHeaderIncluded_withoutDeprecationHeader_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecationHeaderIncluded()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("deprecationHeaderIncluded");
    }

    @Test
    void deprecationHeaderIncluded_withDeprecationHeader_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/deprecation-valid.yaml")
                                        .checkDeprecation()
                                        .deprecationHeaderIncluded()
                                        .validate());
    }

    @Test
    void deprecationHeaderIncluded_shouldDetectMissingHeader() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecationHeaderIncluded()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/legacy/products"));
    }

    // Rule: deprecatedOperationsShouldProvideAlternative

    @Test
    void deprecatedOperationsShouldProvideAlternative_withoutGuidance_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsShouldProvideAlternative()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("deprecatedOperationsShouldProvideAlternative");
    }

    @Test
    void deprecatedOperationsShouldProvideAlternative_withMigrationGuide_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/deprecation-valid.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsShouldProvideAlternative()
                                        .validate());
    }

    @Test
    void deprecatedOperationsShouldProvideAlternative_shouldDetectMissingMigration() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsShouldProvideAlternative()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/v1/legacy/orders"));
    }

    // Integration Tests

    @Test
    void allDeprecationRules_onViolations_shouldDetectAll() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .checkDeprecation()
                                        .deprecationHeaderIncluded()
                                        .checkDeprecation()
                                        .deprecatedOperationsShouldProvideAlternative()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(3);

        var ruleNames = exception.getViolations().stream().map(v -> v.ruleName()).toList();
        assertThat(ruleNames).contains("deprecatedOperationsMustHaveSunsetHeader");
        assertThat(ruleNames).contains("deprecationHeaderIncluded");
        assertThat(ruleNames).contains("deprecatedOperationsShouldProvideAlternative");
    }

    @Test
    void allDeprecationRules_onValidSpec_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/deprecation-valid.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .checkDeprecation()
                                        .deprecationHeaderIncluded()
                                        .checkDeprecation()
                                        .deprecatedOperationsShouldProvideAlternative()
                                        .validate());
    }

    // Violation Details

    @Test
    void deprecationRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/deprecation-violations.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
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
                        });
    }

    @Test
    void deprecationRules_shouldNotFlagNonDeprecatedOperations() {
        // deprecation-valid.yaml has /v2/users which is not deprecated
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/deprecation-valid.yaml")
                                        .checkDeprecation()
                                        .deprecatedOperationsMustHaveSunsetHeader()
                                        .checkDeprecation()
                                        .deprecationHeaderIncluded()
                                        .checkDeprecation()
                                        .deprecatedOperationsShouldProvideAlternative()
                                        .validate());
    }
}
