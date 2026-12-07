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
                .isThrownBy(() ->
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
        assertThatThrownBy(() ->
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
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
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
    void shouldSupportExceptions() {
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .except("/*")
                                .withJustification("Development environment")
                                .validate());
    }

    @Test
    void shouldSupportCustomRules() {
        assertThatThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkCustom(
                                        "titleMustStartWithValid",
                                        spec -> {
                                            if (!spec.getInfo().getTitle().startsWith("Valid")) {
                                                return java.util.List.of(
                                                        new org.acme.openapi.violations.Violation(
                                                                "titleMustStartWithValid",
                                                                "Title must start with 'Valid'",
                                                                "info.title",
                                                                spec.getInfo().getTitle(),
                                                                "Valid "
                                                                        + spec.getInfo().getTitle(),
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
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkVersioning()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("pathsMustIncludeVersion");
    }

    @Test
    void shouldSupportDisablingReferenceResolution() {
        var unresolved =
                org.acme.openapi.parser.OpenApiParser.parseResource(
                        "/fixtures/valid-api.yaml", false);

        assertThat(unresolved).isNotNull();
        var userListSchema =
                unresolved
                        .getPaths()
                        .get("/users")
                        .getGet()
                        .getResponses()
                        .get("200")
                        .getContent()
                        .get("application/json")
                        .getSchema();
        assertThat(userListSchema.get$ref()).isEqualTo("#/components/schemas/UserList");
    }

    @Test
    void shouldSupportSeverityAwareValidation() {
        // invalid-api.yaml has SHOULD violations (e.g., allOperationsIncludeExamples)
        // and MUST violations (e.g., collectionsMustUsePluralNouns)
        var mustViolations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkDocumentation()
                        .allOperationsIncludeExamples()
                        .getViolations(org.acme.openapi.rules.RequirementLevel.MUST);

        assertThat(mustViolations)
                .isNotEmpty()
                .allMatch(v -> v.ruleName().equals("collectionsMustUsePluralNouns"));

        var shouldViolations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkDocumentation()
                        .allOperationsIncludeExamples()
                        .getViolations(org.acme.openapi.rules.RequirementLevel.SHOULD);

        assertThat(shouldViolations)
                .isNotEmpty()
                .allMatch(v -> v.ruleName().equals("allOperationsIncludeExamples"));

        // validateMustOnly passes when only SHOULD rules fail
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkDocumentation()
                                .allOperationsIncludeExamples()
                                .validateMustOnly());
    }

    @Test
    void shouldSupportOpenApi31SchemaTypesArray() {
        var spec = new io.swagger.v3.oas.models.OpenAPI().openapi("3.1.0");
        var limitSchema = new io.swagger.v3.oas.models.media.Schema<>();
        limitSchema.setTypes(java.util.Set.of("integer", "null"));

        var itemsSchema = new io.swagger.v3.oas.models.media.Schema<>();
        itemsSchema.setTypes(java.util.Set.of("array", "null"));

        var op =
                new io.swagger.v3.oas.models.Operation()
                        .addParametersItem(
                                new io.swagger.v3.oas.models.parameters.QueryParameter()
                                        .name("limit")
                                        .schema(limitSchema))
                        .addParametersItem(
                                new io.swagger.v3.oas.models.parameters.QueryParameter()
                                        .name("offset")
                                        .schema(limitSchema))
                        .responses(
                                new io.swagger.v3.oas.models.responses.ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new io.swagger.v3.oas.models.responses.ApiResponse()
                                                        .description("OK")
                                                        .content(
                                                                new io.swagger.v3.oas.models.media
                                                                                .Content()
                                                                        .addMediaType(
                                                                                "application/json",
                                                                                new io.swagger.v3
                                                                                                .oas
                                                                                                .models
                                                                                                .media
                                                                                                .MediaType()
                                                                                        .schema(
                                                                                                itemsSchema)))));

        var paths = new io.swagger.v3.oas.models.Paths();
        paths.addPathItem("/v1/items", new io.swagger.v3.oas.models.PathItem().get(op));
        spec.setPaths(paths);

        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(spec)
                                .checkQueryParameter()
                                .queryParametersHaveSchema()
                                .checkQueryParameter()
                                .reservedParameterNamesFollowConvention()
                                .checkPagination()
                                .collectionsSupportPagination()
                                .validate());
    }

    @Test
    void shouldFormatViolationsAsJson() {
        var violations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .getViolations();

        var json = org.acme.openapi.violations.ViolationFormatter.formatJson(violations);

        assertThat(json)
                .startsWith("{")
                .contains("\"violationCount\":")
                .contains("\"ruleName\": \"collectionsMustUsePluralNouns\"")
                .contains("\"location\": \"paths./user\"");
    }
}
