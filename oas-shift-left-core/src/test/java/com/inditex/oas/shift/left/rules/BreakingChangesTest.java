package com.inditex.oas.shift.left.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.violations.OasValidationException;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BreakingChangesTest {

    private final VersioningRules.BreakingChangeRule rule =
            new VersioningRules.BreakingChangeRule();

    @Test
    void shouldPassWhenSpecsAreIdentical() {
        var oldSpec = createBaseSpec();
        var newSpec = createBaseSpec();

        var violations = rule.validate(oldSpec, newSpec);
        assertThat(violations).isEmpty();
    }

    @Test
    void shouldFailWhenPathIsRemoved() {
        var oldSpec = createBaseSpec();
        var newSpec = new OpenAPI().paths(new Paths());

        var violations = rule.validate(oldSpec, newSpec);
        assertThat(violations)
                .anyMatch(v ->
                        v.location().equals("paths./items")
                                && v.actualValue().contains("Path removed"));
    }

    @Test
    void shouldFailWhenOperationIsRemoved() {
        var oldSpec = createBaseSpec();
        var newSpec = createBaseSpec();
        newSpec.getPaths().get("/items").setGet(null);

        var violations = rule.validate(oldSpec, newSpec);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).location()).isEqualTo("paths./items.get");
        assertThat(violations.get(0).actualValue()).contains("GET operation removed");
    }

    @Test
    void shouldFailWhenSchemaFieldIsRemoved() {
        var oldSpec = createBaseSpec();
        var newSpec = createBaseSpec();
        ((ObjectSchema) newSpec.getComponents().getSchemas().get("Item"))
                .getProperties()
                .remove("name");

        var violations = rule.validate(oldSpec, newSpec);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).location())
                .isEqualTo("components.schemas.Item.properties.name");
        assertThat(violations.get(0).actualValue()).contains("Field removed");
    }

    @Test
    void shouldSupportFluentBreakingChangeDetectionAndBulkRemovals() {
        var oldSpec = createBaseSpec();
        var identicalSpec = createBaseSpec();
        var emptyNewSpec = new OpenAPI();

        var validBuilder = OasShiftLeft.from(identicalSpec).detectBreakingChanges();
        assertThat(validBuilder.isValid(oldSpec)).isTrue();
        assertThatNoException().isThrownBy(() -> validBuilder.validate(oldSpec));

        var breakingBuilder = OasShiftLeft.from(emptyNewSpec).detectBreakingChanges();
        assertThat(breakingBuilder.isValid(oldSpec)).isFalse();
        assertThat(breakingBuilder.getViolations(oldSpec))
                .extracting("location")
                .contains("paths", "components.schemas");
        assertThatThrownBy(() -> breakingBuilder.validate(oldSpec))
                .isInstanceOf(OasValidationException.class);

        assertThatThrownBy(() -> OasShiftLeft.from(emptyNewSpec).detectBreakingChanges().validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("baseline");

        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.from(identicalSpec)
                                .detectBreakingChangesAgainst(oldSpec)
                                .validate());

        assertThatThrownBy(() ->
                        OasShiftLeft.from(emptyNewSpec)
                                .detectBreakingChangesAgainst(oldSpec)
                                .validate())
                .isInstanceOf(OasValidationException.class);
    }

    @Test
    void shouldSupportDetectBreakingChangesAgainstResourceAndFile(@TempDir Path tempDir)
            throws Exception {
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.fromResource("/fixtures/valid-api.yaml")
                                .detectBreakingChangesAgainstResource("/fixtures/valid-api.yaml")
                                .validate());

        var specFile = tempDir.resolve("v1.yaml");
        Files.writeString(
                specFile,
                """
                openapi: 3.0.3
                info:
                  title: File API
                  version: 1.0.0
                paths:
                  /v1/items:
                    get:
                      responses:
                        '200':
                          description: OK
                """);
        assertThatNoException()
                .isThrownBy(() ->
                        OasShiftLeft.from(specFile.toString())
                                .detectBreakingChangesAgainst(specFile.toString())
                                .validate());
    }

    private OpenAPI createBaseSpec() {
        var openApi = new OpenAPI();

        // Path with GET
        var paths = new Paths();
        var pathItem = new PathItem().get(new Operation().operationId("getItems"));
        paths.addPathItem("/items", pathItem);
        openApi.setPaths(paths);

        // Schema with property
        var itemSchema =
                new ObjectSchema()
                        .addProperty("id", new Schema<>().type("string"))
                        .addProperty("name", new Schema<>().type("string"));

        var components = new Components().addSchemas("Item", itemSchema);
        openApi.setComponents(components);

        return openApi;
    }
}
