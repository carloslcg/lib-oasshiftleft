package org.acme.openapi.standards.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

/**
 * Tests for edge cases with empty or minimal OpenAPI specifications.
 *
 * <p>Validates that the framework handles edge cases gracefully: empty paths, minimal specs,
 * missing optional fields, and null values. Ensures rules don't fail on valid but minimal API
 * definitions.
 *
 * @see org.acme.openapi.standards.OpenApiStandards
 */
class EmptySpecEdgeCasesTest {

    // Empty Paths

    @Test
    void emptySpec_withNoPaths_shouldPassAllRules() {
        // Spec with no paths should pass all path-based rules
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .checkVersioning()
                                        .checkResourceNesting()
                                        .maximumDepth(3)
                                        .validate());
    }

    @Test
    void emptySpec_withNoOperations_shouldPassOperationRules() {
        // Spec with no operations should pass operation-based rules
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkHttpMethods()
                                        .getCannotHaveRequestBody()
                                        .checkHttpMethods()
                                        .postCreationReturns201WithLocation()
                                        .checkDocumentation()
                                        .allOperationsHaveDescriptions()
                                        .validate());
    }

    @Test
    void emptySpec_withNoSchemas_shouldPassSchemaRules() {
        // Spec with no schemas should pass schema-based rules
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkSchema()
                                        .noInlineSchemas()
                                        .checkSchema()
                                        .allSchemasNamed()
                                        .validate());
    }

    // Minimal Valid Specs

    @Test
    void emptySpec_shouldReturnEmptyViolationsList() {
        // Empty spec should produce zero violations
        // Need to use validate() or convert to StandardsBuilder
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .checkVersioning()
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .validate());
    }

    @Test
    void emptySpec_isValidShouldReturnTrue() {
        // Empty spec should be considered valid
        // Convert from StandardsBuilder (not ExceptionalRule) to use isValid()
        var builder = OpenApiStandards.fromResource("/fixtures/empty-spec.yaml");
        builder.checkResourceNaming().collectionsMustUsePluralNouns();
        builder.checkVersioning();

        assertThat(builder.isValid()).isTrue();
    }

    // Security Edge Cases

    @Test
    void emptySpec_withGlobalSecurity_shouldPassAuthRequirements() {
        // Empty spec with global security should pass auth requirements
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkSecurity()
                                        .allEndpointsRequireAuthByDefault()
                                        .validate());
    }

    @Test
    void emptySpec_withHttpsServer_shouldPassHttpsRequirement() {
        // Empty spec with HTTPS server should pass
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .validate());
    }

    // Documentation Edge Cases

    @Test
    void emptySpec_withCompleteInfo_shouldPassInfoObjectRule() {
        // Empty spec with complete info should pass documentation requirements
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                                        .checkDocumentation()
                                        .infoObjectComplete()
                                        .validate());
    }

    // Multiple Rules on Empty Spec

    @Test
    void emptySpec_withAllRules_shouldPass() {
        // Empty spec should pass comprehensive rule set
        assertThatNoException()
                .isThrownBy(
                        () ->
                                OpenApiStandards.fromResource("/fixtures/empty-spec.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .checkResourceNaming()
                                        .pathSegmentsMustUseKebabCase()
                                        .checkVersioning()
                                        .checkResourceNesting()
                                        .maximumDepth(3)
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .checkSecurity()
                                        .allEndpointsRequireAuthByDefault()
                                        .checkSecurity()
                                        .noBasicAuthOverHttp()
                                        .checkSecurity()
                                        .noSensitiveDataInUrls()
                                        .checkHttpMethods()
                                        .getCannotHaveRequestBody()
                                        .checkHttpMethods()
                                        .postCreationReturns201WithLocation()
                                        .checkSchema()
                                        .noInlineSchemas()
                                        .checkSchema()
                                        .allSchemasNamed()
                                        .validate());
    }
}
