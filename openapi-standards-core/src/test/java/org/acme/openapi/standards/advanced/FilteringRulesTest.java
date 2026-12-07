package org.acme.openapi.standards.advanced;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for filter parameter documentation validation rules.
 *
 * <p>Validates that collection endpoints document their filter parameters with clear descriptions.
 *
 * @see org.acme.openapi.rules.FilteringRules
 * @see org.acme.openapi.checkers.FilteringChecker
 */
class FilteringRulesTest {

    // Rule: allFilterParametersDocumented

    @Test
    void allFilterParametersDocumented_withoutDescriptions_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allFilterParametersDocumented");
    }

    @Test
    void allFilterParametersDocumented_withDescriptions_shouldPass() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-valid.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate());
    }

    @Test
    void allFilterParametersDocumented_shouldDetectStatusFilterViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v -> v.location().contains("/users") && v.actualValue().contains("status"));
    }

    @Test
    void allFilterParametersDocumented_shouldDetectTypeFilterViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/users") && v.actualValue().contains("type"));
    }

    @Test
    void allFilterParametersDocumented_shouldDetectCategoryFilterViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("/products")
                                        && v.actualValue().contains("category"));
    }

    @Test
    void allFilterParametersDocumented_shouldDetectPriceRangeViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("/products")
                                        && v.actualValue().contains("minPrice"))
                .anyMatch(
                        v ->
                                v.location().contains("/products")
                                        && v.actualValue().contains("maxPrice"));
    }

    @Test
    void allFilterParametersDocumented_shouldDetectBooleanFilterViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("/products")
                                        && v.actualValue().contains("isActive"));
    }

    @Test
    void allFilterParametersDocumented_shouldDetectSearchQueryViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(v -> v.location().contains("/orders") && v.actualValue().contains("q"));
    }

    @Test
    void allFilterParametersDocumented_shouldDetectDateRangeViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .anyMatch(
                        v ->
                                v.location().contains("/orders")
                                        && v.actualValue().contains("startDate"))
                .anyMatch(
                        v ->
                                v.location().contains("/orders")
                                        && v.actualValue().contains("endDate"));
    }

    @Test
    void allFilterParametersDocumented_shouldIgnorePaginationParameters() {
        // Pagination params (limit, offset) should not be flagged as filter violations
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        // Should not flag 'limit' parameter in /users endpoint
        assertThat(exception.getViolations()).noneMatch(v -> v.actualValue().contains("'limit'"));
    }

    @Test
    void allFilterParametersDocumented_shouldIgnoreNonCollectionEndpoints() {
        // /users/{userId} is not a collection endpoint, should be ignored
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-valid.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate());
    }

    @Test
    void allFilterParametersDocumented_shouldAllowWellDocumentedFilters() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-valid.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
                                        .validate());
    }

    // Violation Details

    @Test
    void filteringRules_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/filtering-violations.yaml")
                                        .checkFiltering()
                                        .allFilterParametersDocumented()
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
                            assertThat(violation.actualValue()).contains("Filter parameter");
                        });
    }
}
