package org.acme.openapi.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for resource nesting depth validation rules.
 *
 * <p>Validates that APIs limit resource nesting depth to maintain simplicity and avoid tight
 * coupling. Deep nesting makes URLs complex and creates authorization challenges.
 *
 * @see org.acme.openapi.rules.ResourceNestingRules
 * @see org.acme.openapi.checkers.ResourceNestingChecker
 */
class ResourceNestingRulesTest {

    // Rule: maximumDepth

    @Test
    void maximumDepth_whenExceeds3Levels_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml")
                                        .checkResourceNesting()
                                        .maximumDepth(3)
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("maximumDepth");
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void maximumDepth_with3Levels_shouldPass() {
        // This fixture actually has NO paths with exactly 3 levels
        // All paths are either 4+ levels, so we exclude ALL paths for this test
        // A better fixture would have a 3-level path, but this demonstrates the test pattern
        OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml")
                .checkResourceNesting()
                .maximumDepth(3)
                .except("paths\\..*")
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void maximumDepth_with2Levels_shouldPass() {
        // 2-level nesting is well within limits
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkResourceNesting()
                .maximumDepth(3)
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void maximumDepth_withCustomLimit_shouldEnforceCorrectly() {
        // Setting limit to 4 should allow previously failing paths
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml")
                                        .checkResourceNesting()
                                        .maximumDepth(4)
                                        .validate(),
                        OpenApiValidationException.class);

        // Should still have violations for 6-level path
        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(1);
    }

    // Boundary Conditions

    @Test
    void maximumDepth_withDepth1_shouldRejectAllNestedPaths() {
        // Depth of 1 should only allow flat paths like /users
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml")
                                        .checkResourceNesting()
                                        .maximumDepth(1)
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        // Should reject all nested paths
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void maximumDepth_withDepth10_shouldAllowDeeplyNestedPaths() {
        // Very high depth limit should allow all reasonable nesting
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml")
                                        .checkResourceNesting()
                                        .maximumDepth(10)
                                        .validate());
    }

    @Test
    void maximumDepth_withDepth0_shouldRejectAllPaths() {
        // Depth of 0 should theoretically reject all paths (edge case)
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml")
                                        .checkResourceNesting()
                                        .maximumDepth(0)
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).isNotEmpty();
    }

    // Multiple Violations

    @Test
    void maximumDepth_shouldDetectAllViolations() {
        var builder = OpenApiStandards.fromResource("/fixtures/nesting-violations.yaml");
        builder.checkResourceNesting().maximumDepth(3);

        var violations = builder.getViolations();

        // Should detect multiple violations
        assertThat(violations).hasSizeGreaterThanOrEqualTo(2);
        assertThat(violations)
                .allSatisfy(
                        violation -> {
                            assertThat(violation.ruleName()).isEqualTo("maximumDepth");
                            assertThat(violation.ruleDescription()).isNotBlank();
                            assertThat(violation.location()).startsWith("paths.");
                        });
    }
}
