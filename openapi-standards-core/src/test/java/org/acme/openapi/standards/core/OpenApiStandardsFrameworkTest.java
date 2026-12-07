package org.acme.openapi.standards.core;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for the OpenAPI Standards framework itself.
 *
 * <p>Validates the framework's core functionality, fluent API design, and builder pattern. Tests
 * basic integration across multiple rule categories to ensure the framework operates correctly.
 *
 * @see OpenApiStandards
 */
class OpenApiStandardsFrameworkTest implements WithAssertions {

    @Test
    void shouldPassForValidApi() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .checkSecurity()
                                        .allEndpointsRequireAuthByDefault()
                                        .checkDocumentation()
                                        .infoObjectComplete()
                                        .checkDocumentation()
                                        .allOperationsHaveDescriptions()
                                        .validate());
    }

    @Test
    void shouldFailForInvalidApi() {
        assertThatThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .checkSecurity()
                                        .allEndpointsRequireAuthByDefault()
                                        .checkDocumentation()
                                        .infoObjectComplete()
                                        .checkDocumentation()
                                        .allOperationsHaveDescriptions()
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class)
                .hasMessageContaining("OpenAPI Standards Violations");
    }

    @Test
    void shouldReportMultipleViolations() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("collectionsMustUsePluralNouns");
    }

    @Test
    void shouldSupportExceptions() {
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .except("/*")
                                        .withJustification("Development environment")
                                        .validate());
    }

    @Test
    void shouldSupportCustomRules() {
        assertThatThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkCustom(
                                                "titleMustStartWithValid",
                                                spec -> {
                                                    if (!spec.getInfo()
                                                            .getTitle()
                                                            .startsWith("Valid")) {
                                                        return java.util.List.of(
                                                                new org.acme.openapi.violations
                                                                        .Violation(
                                                                        "titleMustStartWithValid",
                                                                        "Title must start with 'Valid'",
                                                                        "info.title",
                                                                        spec.getInfo().getTitle(),
                                                                        "Valid "
                                                                                + spec.getInfo()
                                                                                        .getTitle(),
                                                                        "Add 'Valid' prefix"));
                                                    }
                                                    return java.util.List.of();
                                                })
                                        .validate())
                .isInstanceOf(OpenApiValidationException.class);
    }

    @Test
    void shouldReturnViolationsWithoutThrowing() {
        var builder = OpenApiStandards.fromResource("/fixtures/invalid-api.yaml");
        builder.checkResourceNaming().collectionsMustUsePluralNouns();
        var violations = builder.getViolations();

        assertThat(violations).isNotEmpty();
    }

    @Test
    void shouldCheckValidity() {
        var validBuilder = OpenApiStandards.fromResource("/fixtures/valid-api.yaml");
        validBuilder.checkResourceNaming().collectionsMustUsePluralNouns();
        boolean valid = validBuilder.isValid();

        assertThat(valid).isTrue();

        var invalidBuilder = OpenApiStandards.fromResource("/fixtures/invalid-api.yaml");
        invalidBuilder.checkResourceNaming().collectionsMustUsePluralNouns();
        boolean invalid = invalidBuilder.isValid();

        assertThat(invalid).isFalse();
    }

    @Test
    void shouldDetectMissingVersioning() {
        var exception =
                catchThrowableOfType(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkVersioning()
                                        .validate(),
                        OpenApiValidationException.class);

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("pathsMustIncludeVersion");
    }
}
