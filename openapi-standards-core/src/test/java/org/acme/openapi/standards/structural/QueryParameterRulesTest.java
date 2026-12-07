package org.acme.openapi.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for query parameter naming, typing, and convention validation rules.
 *
 * <p>Validates that APIs follow query parameter best practices: consistent naming conventions,
 * schema requirements, appropriate typing for filter parameters, and standard conventions for
 * reserved parameter names.
 *
 * @see org.acme.openapi.rules.QueryParameterRules
 * @see org.acme.openapi.checkers.QueryParameterChecker
 */
class QueryParameterRulesTest {

    // Rule: queryParametersFollowNamingConvention

    @Test
    void queryParametersFollowNamingConvention_withMixedConventions_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("queryParametersFollowNamingConvention");
    }

    @Test
    void queryParametersFollowNamingConvention_withCamelCase_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-valid.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .validate());
    }

    @Test
    void queryParametersFollowNamingConvention_shouldDetectMixedCamelAndSnake() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.actualValue() != null
                                        && v.actualValue().contains("camelCase")
                                        && v.actualValue().contains("snake_case"));
    }

    @Test
    void queryParametersFollowNamingConvention_shouldDetectNonStandardNaming() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.actualValue() != null && v.actualValue().contains("naming"));
    }

    // Rule: queryParametersHaveSchema

    @Test
    void queryParametersHaveSchema_withoutSchema_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("queryParametersHaveSchema");
    }

    @Test
    void queryParametersHaveSchema_withSchema_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-valid.yaml")
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
                                        .validate());
    }

    @Test
    void queryParametersHaveSchema_shouldDetectMissingType() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v -> v.location().contains("status") || v.location().contains("category"));
    }

    // Rule: filteringParametersAreTyped

    @Test
    void filteringParametersAreTyped_withImproperDateTypes_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("filteringParametersAreTyped");
    }

    @Test
    void filteringParametersAreTyped_withProperTypes_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-valid.yaml")
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .validate());
    }

    @Test
    void filteringParametersAreTyped_shouldDetectDateTimeViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        var violations = exception.getViolations();
        assertThat(violations)
                .anyMatch(v -> v.location().contains("createdAt"))
                .anyMatch(v -> v.location().contains("before") || v.location().contains("after"));
    }

    @Test
    void filteringParametersAreTyped_shouldDetectBooleanViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        var violations = exception.getViolations();
        assertThat(violations)
                .anyMatch(v -> v.location().contains("isActive"))
                .anyMatch(v -> v.location().contains("hasPermission"));
    }

    // Rule: reservedParameterNamesFollowConvention

    @Test
    void reservedParameterNamesFollowConvention_withImproperTypes_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("reservedParameterNamesFollowConvention");
    }

    @Test
    void reservedParameterNamesFollowConvention_withProperTypes_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-valid.yaml")
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate());
    }

    @Test
    void reservedParameterNamesFollowConvention_shouldDetectPaginationViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        var violations = exception.getViolations();
        assertThat(violations)
                .anyMatch(v -> v.location().contains("limit"))
                .anyMatch(v -> v.location().contains("offset") || v.location().contains("page"));
    }

    @Test
    void reservedParameterNamesFollowConvention_shouldDetectSortViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        var violations = exception.getViolations();
        assertThat(violations)
                .anyMatch(v -> v.location().contains("sort") || v.location().contains("sortBy"));
    }

    // Integration Tests

    @Test
    void allQueryParameterRules_onViolations_shouldDetectAll() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(4);

        var ruleNames = exception.getViolations().stream().map(v -> v.ruleName()).toList();
        assertThat(ruleNames).contains("queryParametersFollowNamingConvention");
        assertThat(ruleNames).contains("queryParametersHaveSchema");
        assertThat(ruleNames).contains("filteringParametersAreTyped");
        assertThat(ruleNames).contains("reservedParameterNamesFollowConvention");
    }

    @Test
    void allQueryParameterRules_onValidSpec_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-valid.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate());
    }

    // Violation Details

    @Test
    void queryParameterRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-violations.yaml")
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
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
    void queryParameterRules_shouldNotFlagEndpointsWithoutParameters() {
        // query-parameter-valid.yaml has /v1/status with no query parameters
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/query-parameter-valid.yaml")
                                        .checkQueryParameter()
                                        .queryParametersFollowNamingConvention()
                                        .checkQueryParameter()
                                        .queryParametersHaveSchema()
                                        .checkQueryParameter()
                                        .filteringParametersAreTyped()
                                        .checkQueryParameter()
                                        .reservedParameterNamesFollowConvention()
                                        .validate());
    }
}
