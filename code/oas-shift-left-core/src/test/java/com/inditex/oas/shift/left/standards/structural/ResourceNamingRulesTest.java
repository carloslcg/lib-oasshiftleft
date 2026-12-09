package com.inditex.oas.shift.left.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for resource naming convention validation rules.
 *
 * <p>Validates that API resources follow consistent naming patterns: plural nouns for collections
 * and kebab-case for multi-word path segments.
 *
 * @see com.inditex.oas.shift.left.rules.ResourceNamingRules
 * @see com.inditex.oas.shift.left.checkers.ResourceNamingChecker
 */
class ResourceNamingRulesTest {

    // Rule: collectionsMustUsePluralNouns

    @Test
    void collectionsMustUsePluralNouns_withSingularResource_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("collectionsMustUsePluralNouns");
    }

    @Test
    void collectionsMustUsePluralNouns_withPluralResources_shouldPass() {
        // Collections using plural nouns should pass
        OasShiftLeft.fromResource("/fixtures/http-method-violations.yaml")
                .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void collectionsMustUsePluralNouns_withSingleItemPath_shouldPass() {
        // Single item paths like /users/{userId} should pass
        OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: pathSegmentsMustUseKebabCase

    @Test
    void pathSegmentsMustUseKebabCase_withCamelCase_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("pathSegmentsMustUseKebabCase");
    }

    @Test
    void pathSegmentsMustUseKebabCase_withSnakeCase_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).isNotEmpty();
    }

    @Test
    void pathSegmentsMustUseKebabCase_withKebabCase_shouldPass() {
        // Paths using kebab-case should pass
        OasShiftLeft.fromResource("/fixtures/http-method-violations.yaml")
                .checkResourceNaming()
                .pathSegmentsMustUseKebabCase()
                .validate();

        // No exception thrown = test passes
    }

    // Violation Message Quality

    @Test
    void collectionsMustUsePluralNouns_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(violation -> {
                    // All violations should have these fields populated
                    assertThat(violation.ruleName()).isNotBlank();
                    assertThat(violation.ruleDescription()).isNotBlank();
                    assertThat(violation.location()).isNotBlank();
                });
    }

    @Test
    void pathSegmentsMustUseKebabCase_shouldProvideDetailedViolationInfo() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .allSatisfy(violation -> {
                    assertThat(violation.ruleName()).isEqualTo("pathSegmentsMustUseKebabCase");
                    assertThat(violation.ruleDescription()).contains("kebab-case");
                    assertThat(violation.location()).startsWith("paths.");
                });
    }

    // Multiple Violations

    @Test
    void collectionsMustUsePluralNouns_shouldDetectAllViolations() {
        var builder = OasShiftLeft.fromResource("/fixtures/invalid-api.yaml");
        builder.checkResourceNaming().collectionsMustUsePluralNouns();

        var violations = builder.getViolations();

        // invalid-api.yaml has /user which should be /users
        assertThat(violations).hasSizeGreaterThanOrEqualTo(1);
        assertThat(violations)
                .extracting("location")
                .anyMatch(location -> location.toString().contains("/user"));
    }

    @Test
    void pathSegmentsMustUseKebabCase_shouldDetectAllViolations() {
        var builder = OasShiftLeft.fromResource("/fixtures/invalid-api.yaml");
        builder.checkResourceNaming().pathSegmentsMustUseKebabCase();

        var violations = builder.getViolations();

        // invalid-api.yaml has both user_profiles and userSettings violations
        assertThat(violations).hasSizeGreaterThanOrEqualTo(2);
        assertThat(violations)
                .extracting("location")
                .anyMatch(location ->
                        location.toString().contains("user_profiles")
                                || location.toString().contains("userSettings"));
    }
}
