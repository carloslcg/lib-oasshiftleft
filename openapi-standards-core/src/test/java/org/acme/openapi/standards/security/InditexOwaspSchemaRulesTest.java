package org.acme.openapi.standards.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.NumberSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.parameters.PathParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.math.BigDecimal;
import java.util.List;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/** Tests for Inditex OWASP input-bounding and schema completeness rules (Step 2). */
@SuppressWarnings("unchecked")
class InditexOwaspSchemaRulesTest {

    @Test
    void stringsHaveMaxLength_shouldRejectUnboundedStringsInSchemasAndParameters() {
        var userSchema = new ObjectSchema().addProperty("bio", new StringSchema());
        var param = new PathParameter().name("userId").schema(new StringSchema());
        var op = new Operation().addParametersItem(param);
        var spec =
                new OpenAPI()
                        .components(new Components().addSchemas("User", userSchema))
                        .paths(
                                new Paths()
                                        .addPathItem("/v1/users/{userId}", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .stringsHaveMaxLength()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("ruleName")
                .containsOnly("stringsHaveMaxLength");
    }

    @Test
    void stringsHaveMaxLength_shouldPassWhenBoundedOrUuidDateEmailEnum() {
        var boundedString = new StringSchema().maxLength(100);
        var patternString = new StringSchema().pattern("^[a-z]+$");
        var uuidString = new StringSchema().format("uuid");
        var enumString = new StringSchema();
        enumString.setEnum(List.of("ACTIVE"));
        var userSchema =
                new ObjectSchema()
                        .addProperty("name", boundedString)
                        .addProperty("slug", patternString)
                        .addProperty("id", uuidString)
                        .addProperty("status", enumString);
        var op =
                new Operation()
                        .addParametersItem(new PathParameter().name("id").schema(boundedString));
        var spec =
                new OpenAPI()
                        .components(new Components().addSchemas("User", userSchema))
                        .paths(new Paths().addPathItem("/v1/users/{id}", new PathItem().get(op)));

        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(spec)
                                .checkSchema()
                                .stringsHaveMaxLength()
                                .validate());
    }

    @Test
    void numbersHaveMinMax_shouldRejectUnboundedNumericProperties() {
        var productSchema =
                new ObjectSchema()
                        .addProperty("quantity", new IntegerSchema())
                        .addProperty("price", new NumberSchema().minimum(BigDecimal.ZERO))
                        .addProperty(
                                "boundedScore",
                                new IntegerSchema()
                                        .minimum(BigDecimal.ZERO)
                                        .maximum(BigDecimal.TEN));
        var spec = new OpenAPI().components(new Components().addSchemas("Product", productSchema));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .numbersHaveMinMax()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("location")
                .containsExactlyInAnyOrder(
                        "components.schemas.Product.properties.quantity",
                        "components.schemas.Product.properties.price");
    }

    @Test
    void arraysHaveMaxItems_shouldRejectUnboundedArrays() {
        var tagsArray = new ArraySchema().items(new StringSchema().maxLength(30));
        var boundedArray = new ArraySchema().maxItems(50).items(new StringSchema().maxLength(30));
        var itemSchema =
                new ObjectSchema()
                        .addProperty("tags", tagsArray)
                        .addProperty("boundedTags", boundedArray);
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("Item", itemSchema)
                                        .addSchemas("TagList", new ArraySchema()));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .arraysHaveMaxItems()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("location")
                .containsExactlyInAnyOrder(
                        "components.schemas.Item.properties.tags", "components.schemas.TagList");
    }

    @Test
    void noEmptySchemas_shouldRejectEmptySchemasAndHeadersWithoutSchemas() {
        var emptySchema = new Schema<>();
        var emptyObject = new ObjectSchema();
        var emptyArray = new ArraySchema();
        var composedSchema = new Schema<>().allOf(List.of(new StringSchema()));
        var oneOfSchema = new Schema<>().oneOf(List.of(new StringSchema()));
        var anyOfSchema = new Schema<>().anyOf(List.of(new StringSchema()));
        var refSchema = new Schema<>().$ref("#/components/schemas/Composed");
        var responseWithHeaderWithoutSchema =
                new ApiResponse()
                        .description("OK")
                        .addHeaderObject("X-Request-Id", new Header())
                        .addHeaderObject("X-Empty", new Header().schema(new Schema<>()))
                        .addHeaderObject("X-Typed", new Header().schema(new StringSchema()));
        var op =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse("200", responseWithHeaderWithoutSchema));
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("EmptyPayload", emptySchema)
                                        .addSchemas("EmptyObject", emptyObject)
                                        .addSchemas("EmptyArray", emptyArray)
                                        .addSchemas("Composed", composedSchema)
                                        .addSchemas("OneOf", oneOfSchema)
                                        .addSchemas("AnyOf", anyOfSchema)
                                        .addSchemas("RefAlias", refSchema))
                        .paths(new Paths().addPathItem("/v1/items", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .noEmptySchemas()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(5)
                .extracting("ruleName")
                .containsOnly("noEmptySchemas");
    }

    @Test
    void allParametersHaveSchema_shouldRejectParametersWithoutSchemaOrContent() {
        var headerWithoutSchema = new HeaderParameter().name("X-Tenant-Id");
        var headerWithSchema = new HeaderParameter().name("X-Trace-Id").schema(new StringSchema());
        var headerWithRefSchema =
                new HeaderParameter()
                        .name("X-Ref")
                        .schema(new Schema<>().$ref("#/components/schemas/Id"));
        var headerWithContent =
                new HeaderParameter()
                        .name("X-Json")
                        .content(new Content().addMediaType("application/json", new MediaType()));
        var op =
                new Operation()
                        .addParametersItem(headerWithoutSchema)
                        .addParametersItem(headerWithSchema)
                        .addParametersItem(headerWithRefSchema)
                        .addParametersItem(headerWithContent);
        var spec =
                new OpenAPI().paths(new Paths().addPathItem("/v1/items", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .allParametersHaveSchema()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("ruleName")
                .containsExactly("allParametersHaveSchema");
    }

    @Test
    void responsesHaveSchema_shouldRejectBodyResponsesWithoutSchemaExcept204And304() {
        var okWithoutSchema = new ApiResponse().description("OK");
        var noContent204 = new ApiResponse().description("No Content");
        var notModified304 = new ApiResponse().description("Not Modified");
        var op =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse("200", okWithoutSchema)
                                        .addApiResponse("204", noContent204)
                                        .addApiResponse("304", notModified304));
        var spec =
                new OpenAPI().paths(new Paths().addPathItem("/v1/items", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .responsesHaveSchema()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("location")
                .containsExactly("paths./v1/items.get.responses.200");

        var okWithSchema =
                new ApiResponse()
                        .description("OK")
                        .content(
                                new Content()
                                        .addMediaType(
                                                "application/json",
                                                new MediaType()
                                                        .schema(
                                                                new Schema<Object>()
                                                                        .$ref(
                                                                                "#/components/schemas/Item"))));
        op.getResponses().put("200", okWithSchema);

        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(spec).checkSchema().responsesHaveSchema().validate());
    }

    @Test
    void objectsDefineAdditionalProperties_shouldRejectObjectsAllowingArbitraryProperties() {
        var openObject = new ObjectSchema().addProperty("id", new StringSchema().maxLength(36));
        var closedObject =
                new ObjectSchema()
                        .addProperty("id", new StringSchema().maxLength(36))
                        .additionalProperties(Boolean.FALSE);
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("OpenUser", openObject)
                                        .addSchemas("ClosedUser", closedObject));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSchema()
                                        .objectsDefineAdditionalProperties()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("location")
                .containsExactly("components.schemas.OpenUser");
    }
}
