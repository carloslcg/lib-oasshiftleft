package com.inditex.oas.shift.left.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.PathParameter;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for Inditex naming, SemVer, and example validation rules (Step 1). */
class InditexNamingAndExamplesRulesTest {

    @Test
    void pathParametersUseCamelCase_shouldDetectNonCamelCasePathParameters() {
        var op =
                new Operation()
                        .addParametersItem(new PathParameter().name("user_id"))
                        .addParametersItem(new PathParameter().name("OrderId"));
        var spec =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/users/{user_id}/orders/{OrderId}",
                                                new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.from(spec)
                                        .checkResourceNaming()
                                        .pathParametersUseCamelCase()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("ruleName")
                .containsOnly("pathParametersUseCamelCase");
    }

    @Test
    void pathParametersUseCamelCase_shouldPassForCamelCasePathParameters() {
        var op = new Operation().addParametersItem(new PathParameter().name("userId"));
        var spec =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem("/v1/users/{userId}", new PathItem().get(op)));

        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.from(spec)
                                .checkResourceNaming()
                                .pathParametersUseCamelCase()
                                .validate());
    }

    @Test
    void queryParametersUseCamelCase_shouldRejectSnakeCaseQueryParameters() {
        var op = new Operation().addParametersItem(new QueryParameter().name("page_size"));
        var spec =
                new OpenAPI().paths(new Paths().addPathItem("/v1/users", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.from(spec)
                                        .checkQueryParameter()
                                        .queryParametersUseCamelCase()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("ruleName")
                .containsExactly("queryParametersUseCamelCase");
    }

    @Test
    void schemaPropertiesUseCamelCase_shouldRejectNonCamelCaseProperties() {
        var userSchema =
                new ObjectSchema()
                        .addProperty("first_name", new StringSchema())
                        .addProperty("emailAddress", new StringSchema());
        var spec = new OpenAPI().components(new Components().addSchemas("User", userSchema));

        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.from(spec)
                                        .checkSchema()
                                        .schemaPropertiesUseCamelCase()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("actualValue")
                .containsExactly("first_name");
    }

    @Test
    void schemasAvoidDtoSuffix_shouldRejectDtoSchemaNames() {
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("UserDto", new ObjectSchema())
                                        .addSchemas("OrderDTO", new ObjectSchema())
                                        .addSchemas("Product", new ObjectSchema()));

        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.from(spec)
                                        .checkSchema()
                                        .schemasAvoidDtoSuffix()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("ruleName")
                .containsOnly("schemasAvoidDtoSuffix");
    }

    @Test
    void infoVersionUsesSemVer_shouldEnforceSemanticVersioning() {
        var invalidSpec = new OpenAPI().info(new Info().title("API").version("v1.0"));
        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.from(invalidSpec)
                                        .checkVersioning()
                                        .infoVersionUsesSemVer()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .extracting("ruleName")
                .contains("infoVersionUsesSemVer");

        var validSpec =
                new OpenAPI()
                        .info(new Info().title("API").version("1.2.3-rc.1"))
                        .paths(new Paths().addPathItem("/v1/items", new PathItem()));
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.from(validSpec)
                                .checkVersioning()
                                .infoVersionUsesSemVer()
                                .validate());
    }

    @Test
    void parameterAndPropertyExampleRules_shouldDetectMissingExamples() {
        var propWithoutExample = new StringSchema().description("User email");
        var userSchema = new ObjectSchema().addProperty("email", propWithoutExample);
        var paramWithoutExample = new QueryParameter().name("filter").schema(new StringSchema());
        var op = new Operation().addParametersItem(paramWithoutExample);
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("User", userSchema)
                                        .addParameters(
                                                "tenantId", new QueryParameter().name("tenantId")))
                        .paths(new Paths().addPathItem("/v1/users", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OasValidationException.class,
                        () ->
                                OasShiftLeft.from(spec)
                                        .checkDocumentation()
                                        .allParametersIncludeExamples()
                                        .checkDocumentation()
                                        .allSchemaPropertiesIncludeExamples()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(3)
                .extracting("ruleName")
                .containsOnly("allParametersIncludeExamples", "allSchemaPropertiesIncludeExamples");

        var propWithExamples = new StringSchema();
        propWithExamples.setExamples(List.of("a@example.com"));
        var validUserSchema =
                new ObjectSchema()
                        .addProperty("email", propWithExamples)
                        .addProperty("nested", new ObjectSchema())
                        .addProperty("tags", new ArraySchema())
                        .addProperty("refProp", new Schema<>().$ref("#/components/schemas/Other"));
        var validOp =
                new Operation()
                        .addParametersItem(new QueryParameter().name("p1").example("v1"))
                        .addParametersItem(
                                new QueryParameter()
                                        .name("p2")
                                        .addExample("ex", new Example().value("v2")))
                        .addParametersItem(
                                new QueryParameter()
                                        .name("p3")
                                        .schema(new StringSchema().example("v3")));
        var validSpec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("User", validUserSchema)
                                        .addParameters(
                                                "tenantId",
                                                new QueryParameter()
                                                        .name("tenantId")
                                                        .example("t1")))
                        .paths(new Paths().addPathItem("/v1/users", new PathItem().get(validOp)));

        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.from(validSpec)
                                .checkDocumentation()
                                .allParametersIncludeExamples()
                                .checkDocumentation()
                                .allSchemaPropertiesIncludeExamples()
                                .validate());

        var blankProp = new StringSchema().description("Blank example").example("");
        var blankSchema = new ObjectSchema().addProperty("code", blankProp);
        var blankParam =
                new QueryParameter()
                        .name("q")
                        .example("")
                        .schema(new StringSchema().example("   "));
        var blankSpec =
                new OpenAPI()
                        .components(new Components().addSchemas("Item", blankSchema))
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/items",
                                                new PathItem()
                                                        .get(
                                                                new Operation()
                                                                        .addParametersItem(
                                                                                blankParam))));
        var blankViolations =
                OasShiftLeft.from(blankSpec)
                        .allParametersIncludeExamples()
                        .allSchemaPropertiesIncludeExamples()
                        .getViolations();
        assertThat(blankViolations)
                .extracting("ruleName")
                .containsExactlyInAnyOrder(
                        "allParametersIncludeExamples", "allSchemaPropertiesIncludeExamples");
    }
}
