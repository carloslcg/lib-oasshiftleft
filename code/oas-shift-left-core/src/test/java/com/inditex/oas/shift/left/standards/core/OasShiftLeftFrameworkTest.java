package com.inditex.oas.shift.left.standards.core;

import com.inditex.oas.shift.left.parser.OasParseException;
import com.inditex.oas.shift.left.parser.OasParser;
import com.inditex.oas.shift.left.rules.RequirementLevel;
import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.standards.ValidationScore;
import com.inditex.oas.shift.left.violations.OasValidationException;
import com.inditex.oas.shift.left.violations.Violation;
import com.inditex.oas.shift.left.violations.ViolationFormatter;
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
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for the OpenAPI Standards framework itself.
 *
 * <p>Validates the framework's core functionality, fluent API design, and builder pattern. Tests
 * basic integration across multiple rule categories to ensure the framework operates correctly.
 *
 * @see OasShiftLeft
 */
class OasShiftLeftFrameworkTest implements WithAssertions {

    @Test
    void shouldPassForValidApi() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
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
                        OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
                .isInstanceOf(OasValidationException.class)
                .hasMessageContaining("OAS<< Validation Violations");
    }

    @Test
    void shouldReportMultipleViolations() {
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
    void shouldSupportExceptions() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .except("/*")
                                .withJustification("Development environment")
                                .validate());
    }

    @Test
    void shouldSupportCustomRules() {
        assertThatThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
                .isInstanceOf(OasValidationException.class);
    }

    @Test
    void shouldReturnViolationsWithoutThrowing() {
        var builder = OasShiftLeft.fromResource("/fixtures/invalid-api.yaml");
        builder.checkResourceNaming().collectionsMustUsePluralNouns();
        var violations = builder.getViolations();

        assertThat(violations).isNotEmpty();
    }

    @Test
    void shouldCheckValidity() {
        var validBuilder = OasShiftLeft.fromResource("/fixtures/valid-api.yaml");
        validBuilder.checkResourceNaming().collectionsMustUsePluralNouns();
        boolean valid = validBuilder.isValid();

        assertThat(valid).isTrue();

        var invalidBuilder = OasShiftLeft.fromResource("/fixtures/invalid-api.yaml");
        invalidBuilder.checkResourceNaming().collectionsMustUsePluralNouns();
        boolean invalid = invalidBuilder.isValid();

        assertThat(invalid).isFalse();
    }

    @Test
    void shouldDetectMissingVersioning() {
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
        var unresolved = OasParser.parseResource("/fixtures/valid-api.yaml", false);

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
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkDocumentation()
                        .allOperationsIncludeExamples()
                        .getViolations(RequirementLevel.MUST);

        assertThat(mustViolations)
                .isNotEmpty()
                .allMatch(v -> v.ruleName().equals("collectionsMustUsePluralNouns"));

        var shouldViolations =
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
                        OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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
                        OasShiftLeft.from(spec)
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
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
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

        var score =
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                        .collectionsMustUsePluralNouns()
                        .allOperationsIncludeExamples()
                        .score();
        var scoreJson = ViolationFormatter.formatJson(score);
        assertThat(scoreJson)
                .contains("\"score\":")
                .contains("\"grade\":")
                .contains("\"level\": \"MUST\"")
                .contains("\"level\": \"SHOULD\"");

        var formattedWithScore =
                ViolationFormatter.format(
                        score.violations(),
                        Map.of(),
                        score,
                        "classpath:/fixtures/invalid-api.yaml");
        assertThat(formattedWithScore)
                .contains("classpath:/fixtures/invalid-api.yaml")
                .contains("Score:")
                .contains("[MUST]")
                .contains("[SHOULD]");
        assertThat(formattedWithScore.indexOf("[MUST]"))
                .isLessThan(formattedWithScore.indexOf("[SHOULD]"));

        var controlCharViolation =
                new Violation("ctrl", "desc\b\f\u0001", "loc", "a\n\r\t\"\\", "e", "s");
        assertThat(ViolationFormatter.formatJson(List.of(controlCharViolation)))
                .contains("\\b\\f\\u0001");

        var sarifEmpty = ViolationFormatter.formatSarif(List.of());
        assertThat(sarifEmpty).contains("\"version\": \"2.1.0\"").contains("\"results\": []");

        var mayViolation =
                new Violation(
                        "mayRule",
                        "May desc",
                        "paths./v1/items",
                        42,
                        "a",
                        "e",
                        "Fix it",
                        RequirementLevel.MAY);
        var sarifWithViolations =
                ViolationFormatter.formatSarif(
                        List.of(score.violations().getFirst(), mayViolation),
                        "apis/catalog/rest/openapi-rest.yml");
        assertThat(sarifWithViolations)
                .contains("\"version\": \"2.1.0\"")
                .contains("\"name\": \"OAS<< (oas-shift-left)\"")
                .contains("\"uri\": \"apis/catalog/rest/openapi-rest.yml\"")
                .contains("\"startLine\": 42")
                .contains("\"level\": \"note\"")
                .contains("\"fullyQualifiedName\": \"paths./v1/items\"");

        var sarifFromScore = ViolationFormatter.formatSarif(score);
        assertThat(sarifFromScore)
                .contains("\"level\": \"error\"")
                .contains("\"level\": \"warning\"");
    }

    @Test
    void shouldSupportFileLoadingAndReportParseErrors() {
        var builder =
                OasShiftLeft.from("src/test/resources/fixtures/valid-api.yaml")
                        .checkCustom(spec -> List.of());
        assertThat(builder.isValid()).isTrue();

        assertThatThrownBy(() -> OasShiftLeft.fromResource("/fixtures/non-existent.yaml"))
                .isInstanceOf(OasParseException.class)
                .hasMessageContaining("Resource not found");

        assertThatThrownBy(() -> OasShiftLeft.from("non-existent-file.yaml"))
                .isInstanceOf(OasParseException.class);

        var mustEx =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .validateMustOnly());
        assertThat(mustEx.getViolationCount()).isGreaterThan(0);
    }

    @Test
    void shouldFailFastWhenNoRulesAreRegistered() {
        var builder = OasShiftLeft.from(new OpenAPI());
        assertThat(builder.getSpec()).isNotNull();

        assertThatThrownBy(builder::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No validation rules registered");

        assertThatThrownBy(builder::validateMustOnly)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No validation rules registered");
    }

    @Test
    void shouldApplyBuilderLevelExceptionsRegardlessOfRegistrationOrder() {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                .except(".*")
                                .withJustification("Global waiver before convention")
                                .withConvention(ApiConvention.INDITEX)
                                .validate());
    }

    @Test
    void score_shouldExecuteEachRuleOnlyOnceAndSupportComparableGrades() {
        var invocations = new AtomicInteger();
        var score =
                OasShiftLeft.from(new OpenAPI())
                        .checkCustom(
                                "countingRule",
                                spec -> {
                                    invocations.incrementAndGet();
                                    return List.of();
                                })
                        .score();

        assertThat(invocations.get()).isEqualTo(1);
        assertThat(score.grade()).isGreaterThanOrEqualTo(ValidationScore.Grade.A);
        assertThat(ValidationScore.Grade.A_PLUS.isAtLeast(ValidationScore.Grade.A)).isTrue();
        assertThat(ValidationScore.Grade.B.isAtLeast(ValidationScore.Grade.A)).isFalse();
    }

    @Test
    void shouldSupportFlatRuleChainingWithoutCheckPrefixesAndExposeScoreOnException() {
        var ex =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                                        .collectionsMustUsePluralNouns()
                                        .pathSegmentsMustUseKebabCase()
                                        .allEndpointsRequireAuthByDefault()
                                        .except(".*")
                                        .withJustification("Auth waived for test")
                                        .validate());

        assertThat(ex).isInstanceOf(AssertionError.class);
        assertThat(ex.getScore()).isNotNull();
        assertThat(ex.getScore().errors()).isGreaterThan(0);
        assertThat(ex.getMessage())
                .contains("classpath:/fixtures/invalid-api.yaml")
                .contains("Score:")
                .contains("[MUST]");

        assertThat(new OasValidationException(ex.getViolations()).getScore()).isNull();
    }

    @Test
    void shouldDeduplicateRulesWhenOverridingAfterConventionAndSupportCustomRuleLevels() {
        var builder =
                OasShiftLeft.fromResource("/fixtures/invalid-api.yaml")
                        .withConvention(ApiConvention.INDITEX)
                        .collectionsMustUsePluralNouns()
                        .except("/user")
                        .withJustification("Legacy singular endpoint");

        var score = builder.score();
        assertThat(score.totalRules()).isEqualTo(60);
        assertThat(score.violations())
                .noneMatch(v ->
                        v.ruleName().equals("collectionsMustUsePluralNouns")
                                && v.location().equals("paths./user"));

        var shouldCustomScore =
                OasShiftLeft.from(new OpenAPI())
                        .checkCustom(
                                "customWarningRule",
                                RequirementLevel.SHOULD,
                                spec ->
                                        List.of(
                                                new Violation(
                                                        "customWarningRule",
                                                        "Custom warning",
                                                        "info",
                                                        "actual",
                                                        "expected",
                                                        "suggestion")))
                        .score();
        assertThat(shouldCustomScore.errors()).isZero();
        assertThat(shouldCustomScore.warnings()).isEqualTo(1);
    }
}
