package org.acme.openapi.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for API versioning validation rules.
 *
 * <p>Validates that APIs include version information in paths (e.g., /v1/, /v2/) to enable explicit
 * contract management and deprecation strategies.
 *
 * @see org.acme.openapi.rules.VersioningRules
 * @see org.acme.openapi.checkers.VersioningChecker
 */
class VersioningRulesTest {

    // Rule: pathsMustIncludeVersion

    @Test
    void pathsMustIncludeVersion_whenVersionMissing_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/versioning-violations.yaml")
                                        .checkVersioning()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("pathsMustIncludeVersion");
    }

    @Test
    void pathsMustIncludeVersion_withV1Prefix_shouldPass() {
        // Valid API with /v1/ versioning should pass
        OpenApiStandards.fromResource("/fixtures/http-method-violations.yaml")
                .checkVersioning()
                .validate();

        // No exception thrown = test passes
    }

    @Test
    void pathsMustIncludeVersion_withDifferentVersionFormats_shouldPass() {
        // API paths with version prefix in different formats
        // This tests that v1, v2, v3, etc. are all accepted
        OpenApiStandards.fromResource("/fixtures/documentation-violations.yaml")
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
                        () ->
                                OpenApiStandards.fromResource(
                                                "/fixtures/versioning-violations.yaml")
                                        .checkVersioning()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .allMatch(v -> v.location() != null && !v.location().contains("/v"));
    }
}
