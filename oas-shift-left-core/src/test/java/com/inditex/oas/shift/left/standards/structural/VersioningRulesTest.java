package com.inditex.oas.shift.left.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for API versioning validation rules.
 *
 * <p>Validates that APIs include version information in paths (e.g., /v1/, /v2/) to enable explicit
 * contract management and deprecation strategies.
 *
 * @see com.inditex.oas.shift.left.rules.VersioningRules
 * @see com.inditex.oas.shift.left.checkers.VersioningChecker
 */
class VersioningRulesTest {

    // Rule: pathsMustIncludeVersion

    @Test
    void pathsMustIncludeVersion_whenVersionMissing_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/versioning-violations.yaml")
                                        .checkVersioning()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("pathsMustIncludeVersion");
    }

    @Test
    void pathsMustIncludeVersion_withV1Prefix_shouldPass() {
        // Valid API with /v1/ versioning should pass
        OasShiftLeft.fromResource("/fixtures/http-method-violations.yaml")
                .checkVersioning()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void pathsMustIncludeVersion_withDifferentVersionFormats_shouldPass() {
        // API paths with version prefix in different formats
        // This tests that v1, v2, v3, etc. are all accepted
        OasShiftLeft.fromResource("/fixtures/documentation-violations.yaml")
                .checkVersioning()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void pathsMustIncludeVersion_withMixedPaths_shouldReportOnlyUnversioned() {
        // When API has both versioned and unversioned paths,
        // only unversioned paths should be reported as violations
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/versioning-violations.yaml")
                                        .checkVersioning()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .allMatch(v -> v.location() != null && !v.location().contains("/v"));
    }

    @Test
    void pathsMustIncludeVersionAlias_shouldBehaveIdenticallyToCheckVersioning() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/versioning-violations.yaml")
                                        .pathsMustIncludeVersion()
                                        .validate());

        assertThat(exception).isInstanceOf(AssertionError.class);
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("pathsMustIncludeVersion");

        OasShiftLeft.fromResource("/fixtures/http-method-violations.yaml")
                .pathsMustIncludeVersion()
                .validate();
    }

    @Test
    void
            pathsMustIncludeVersion_whenServerUrlContainsVersionAndInditexExtensionPresent_shouldPass() {
        var spec = OasShiftLeft.fromResource("/fixtures/valid-api.yaml").getSpec();
        spec.addExtension("x-itx-generator", "api-design-skill");

        OasShiftLeft.from(spec).pathsMustIncludeVersion().validate();
        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                .pathsMustIncludeVersion(true)
                .validate();
    }
}
