package com.inditex.oas.shift.left.standards.structural;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.PathParameter;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests for the 9 Inditex REST API White Paper rules added to {@code ApiConvention.INDITEX}. */
class InditexWhitePaperRulesTest {

    @Test
    void collectionResponsesWrapDataArray_shouldRejectRootArrayAndAcceptWrappedObject() {
        var rootArrayOp =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new ApiResponse()
                                                        .content(
                                                                new Content()
                                                                        .addMediaType(
                                                                                "application/json",
                                                                                new MediaType()
                                                                                        .schema(
                                                                                                new ArraySchema())))));
        var invalidSpec =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem("/v1/items", new PathItem().get(rootArrayOp)));

        var violations =
                OasShiftLeft.from(invalidSpec).collectionResponsesWrapDataArray().getViolations();
        assertThat(violations)
                .hasSize(1)
                .extracting("ruleName")
                .containsExactly("collectionResponsesWrapDataArray");

        var wrappedSchema = new ObjectSchema().addProperty("data", new ArraySchema());
        var wrappedOp =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200",
                                                new ApiResponse()
                                                        .content(
                                                                new Content()
                                                                        .addMediaType(
                                                                                "application/json",
                                                                                new MediaType()
                                                                                        .schema(
                                                                                                wrappedSchema)))));
        var validSpec =
                new OpenAPI()
                        .paths(new Paths().addPathItem("/v1/items", new PathItem().get(wrappedOp)));
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.from(validSpec).collectionResponsesWrapDataArray().validate());
    }

    @Test
    void booleanAndDateAndEnumSchemaRules_shouldEnforceInditexPropertyConventions() {
        var statusEnum = new StringSchema();
        statusEnum.setEnum(List.of("active", "IN_PROGRESS"));
        var badSchema =
                new ObjectSchema()
                        .addProperty("enabled", new BooleanSchema())
                        .addProperty("isEnabled", new BooleanSchema())
                        .addProperty("birth", new StringSchema().format("date"))
                        .addProperty("birthDate", new StringSchema().format("date"))
                        .addProperty("updated", new StringSchema().format("date-time"))
                        .addProperty("updatedDateTime", new StringSchema().format("date-time"))
                        .addProperty("createdAt", new StringSchema().format("date-time"))
                        .addProperty("status", statusEnum);
        var badParamEnum = new StringSchema();
        badParamEnum.setEnum(List.of("asc", "DESC"));
        var op =
                new Operation()
                        .addParametersItem(new QueryParameter().name("order").schema(badParamEnum));
        var spec =
                new OpenAPI()
                        .components(new Components().addSchemas("User", badSchema))
                        .paths(new Paths().addPathItem("/v1/users", new PathItem().get(op)));

        var violations =
                OasShiftLeft.from(spec)
                        .booleanPropertiesUseIsPrefix()
                        .datePropertiesUseDateSuffix()
                        .enumValuesUseUpperCase()
                        .getViolations();

        assertThat(violations)
                .extracting("ruleName")
                .contains(
                        "booleanPropertiesUseIsPrefix",
                        "datePropertiesUseDateSuffix",
                        "enumValuesUseUpperCase");
        assertThat(violations)
                .extracting("location")
                .contains(
                        "components.schemas.User.properties.enabled",
                        "components.schemas.User.properties.birth",
                        "components.schemas.User.properties.updated",
                        "components.schemas.User.properties.status",
                        "paths./v1/users.get.parameters.order");
    }

    @Test
    void discriminatorsDefineMapping_shouldValidateDiscriminatorAndRejectBaseOneOf() {
        var missingMappingSchema =
                new ObjectSchema().discriminator(new Discriminator().propertyName("type"));
        var baseWithOneOfSchema =
                new ObjectSchema()
                        .discriminator(
                                new Discriminator()
                                        .propertyName("type")
                                        .mapping(Map.of("A", "#/components/schemas/SubA")));
        baseWithOneOfSchema.setOneOf(List.of(new Schema<>().$ref("#/components/schemas/SubA")));

        var validBaseSchema =
                new ObjectSchema()
                        .discriminator(
                                new Discriminator()
                                        .propertyName("type")
                                        .mapping(Map.of("A", "#/components/schemas/SubA")));

        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSchemas("MissingMapping", missingMappingSchema)
                                        .addSchemas("BaseWithOneOf", baseWithOneOfSchema)
                                        .addSchemas("ValidBase", validBaseSchema));

        var violations = OasShiftLeft.from(spec).discriminatorsDefineMapping().getViolations();
        assertThat(violations)
                .extracting("location")
                .containsExactlyInAnyOrder(
                        "components.schemas.MissingMapping.discriminator",
                        "components.schemas.BaseWithOneOf.discriminator");
    }

    @Test
    void queryParametersAreOptionalWithDefaults_shouldDetectRequiredAndMissingDefault() {
        var reqParam =
                new QueryParameter()
                        .name("filter")
                        .required(true)
                        .schema(new StringSchema()._default("all"));
        var noDefaultParam =
                new QueryParameter().name("limit").required(false).schema(new IntegerSchema());
        var validParam =
                new QueryParameter()
                        .name("offset")
                        .required(false)
                        .schema(new IntegerSchema()._default(0));
        var op =
                new Operation()
                        .addParametersItem(reqParam)
                        .addParametersItem(noDefaultParam)
                        .addParametersItem(validParam);
        var spec =
                new OpenAPI().paths(new Paths().addPathItem("/v1/items", new PathItem().get(op)));

        var violations =
                OasShiftLeft.from(spec).queryParametersAreOptionalWithDefaults().getViolations();
        assertThat(violations)
                .extracting("location")
                .containsExactlyInAnyOrder(
                        "paths./v1/items.get.parameters.filter",
                        "paths./v1/items.get.parameters.limit");
    }

    @Test
    void operationsDefineMandatoryErrorResponses_shouldRequire400And401And403And404() {
        var op =
                new Operation()
                        .addParametersItem(new PathParameter().name("itemId"))
                        .requestBody(new RequestBody().content(new Content()))
                        .responses(new ApiResponses().addApiResponse("200", new ApiResponse()));
        var spec =
                new OpenAPI()
                        .addSecurityItem(new SecurityRequirement().addList("bearer", List.of()))
                        .paths(
                                new Paths()
                                        .addPathItem("/v1/items/{itemId}", new PathItem().put(op)));

        var violations =
                OasShiftLeft.from(spec).operationsDefineMandatoryErrorResponses().getViolations();
        assertThat(violations)
                .extracting("expectedValue")
                .anyMatch(v -> v.toString().contains("400"))
                .anyMatch(v -> v.toString().contains("401"))
                .anyMatch(v -> v.toString().contains("403"))
                .anyMatch(v -> v.toString().contains("404"));

        op.getResponses()
                .addApiResponse("400", new ApiResponse())
                .addApiResponse("401", new ApiResponse())
                .addApiResponse("403", new ApiResponse())
                .addApiResponse("404", new ApiResponse());
        assertThat(
                        OasShiftLeft.from(spec)
                                .operationsDefineMandatoryErrorResponses()
                                .getViolations())
                .isEmpty();
    }

    @Test
    void operationIdsAndTagsRules_shouldEnforceCanonicalOperationIdsAndPascalCaseTags() {
        var badOp1 = new Operation().operationId("createUserPost").tags(List.of("UndeclaredTag"));
        var badOp2 = new Operation().operationId("Delete-User").tags(List.of());
        var goodOp = new Operation().operationId("listUsers").tags(List.of("UsersManagement"));
        var spec =
                new OpenAPI()
                        .addTagsItem(new Tag().name("UsersManagement").description("User ops"))
                        .addTagsItem(new Tag().name("bad_tag").description(""))
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/users",
                                                new PathItem()
                                                        .get(goodOp)
                                                        .post(badOp1)
                                                        .delete(badOp2)));

        var violations =
                OasShiftLeft.from(spec)
                        .operationIdsFollowCanonicalNaming()
                        .tagsAreDeclaredAndPascalCase()
                        .getViolations();

        assertThat(violations)
                .extracting("ruleName")
                .contains("operationIdsFollowCanonicalNaming", "tagsAreDeclaredAndPascalCase");
        assertThat(violations)
                .extracting("location")
                .contains(
                        "paths./v1/users.post.operationId",
                        "paths./v1/users.delete.operationId",
                        "tags.bad_tag",
                        "paths./v1/users.post.tags",
                        "paths./v1/users.delete.tags");
    }
}
