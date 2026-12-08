package org.acme.openapi.standards.core;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import java.util.Set;
import org.acme.openapi.parser.OpenApiParseException;
import org.acme.openapi.parser.OpenApiParser;
import org.acme.openapi.rules.RequirementLevel;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.acme.openapi.violations.Violation;
import org.acme.openapi.violations.ViolationFormatter;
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
                                                return List.of(
                                                        new Violation(
                                                                "titleMustStartWithValid",
                                                                "Title must start with 'Valid'",
                                                                "info.title",
                                                                spec.getInfo().getTitle(),
                                                                "Valid "
                                                                        + spec.getInfo().getTitle(),
                                                                "Add 'Valid' prefix"));
                                            }
                                            return List.of();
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
        var unresolved = OpenApiParser.parseResource("/fixtures/valid-api.yaml", false);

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
                        .getViolations(RequirementLevel.MUST);

        assertThat(mustViolations)
                .isNotEmpty()
                .allMatch(v -> v.ruleName().equals("collectionsMustUsePluralNouns"));

        var shouldViolations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkDocumentation()
                        .allOperationsIncludeExamples()
                        .getViolations(RequirementLevel.SHOULD);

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
        var spec = new OpenAPI().openapi("3.1.0");
        var limitSchema = new Schema<>();
        limitSchema.setTypes(Set.of("integer", "null"));

        var itemsSchema = new Schema<>();
        itemsSchema.setTypes(Set.of("array", "null"));

        var op =
                new Operation()
                        .addParametersItem(new QueryParameter().name("limit").schema(limitSchema))
                        .addParametersItem(new QueryParameter().name("offset").schema(limitSchema))
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new ApiResponse()
                                                        .description("OK")
                                                        .content(
                                                                new Content()
                                                                        .addMediaType(
                                                                                "application/json",
                                                                                new MediaType()
                                                                                        .schema(
                                                                                                itemsSchema)))));

        var paths = new Paths();
        paths.addPathItem("/v1/items", new PathItem().get(op));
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

        var json = ViolationFormatter.formatJson(violations);

        assertThat(json)
                .startsWith("{")
                .contains("\"violationCount\":")
                .contains("\"ruleName\": \"collectionsMustUsePluralNouns\"")
                .contains("\"location\": \"paths./user\"");

        assertThat(ViolationFormatter.format(violations)).contains("collectionsMustUsePluralNouns");
        assertThat(ViolationFormatter.format(List.of())).contains("No violations found");
        assertThat(ViolationFormatter.formatJson(List.of())).contains("\"violationCount\": 0");
    }

    @Test
    void shouldSupportFileLoadingAndReportParseErrors() {
        var builder =
                OpenApiStandards.from("src/test/resources/fixtures/valid-api.yaml")
                        .checkCustom(spec -> List.of());
        assertThat(builder.isValid()).isTrue();

        assertThatThrownBy(() -> OpenApiStandards.fromResource("/fixtures/non-existent.yaml"))
                .isInstanceOf(OpenApiParseException.class)
                .hasMessageContaining("Resource not found");

        assertThatThrownBy(() -> OpenApiStandards.from("non-existent-file.yaml"))
                .isInstanceOf(OpenApiParseException.class);

        var mustEx =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .validateMustOnly());
        assertThat(mustEx.getViolationCount()).isGreaterThan(0);
    }
}
