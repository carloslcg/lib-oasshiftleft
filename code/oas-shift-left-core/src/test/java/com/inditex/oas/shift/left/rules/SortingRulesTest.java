package com.inditex.oas.shift.left.rules;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import org.junit.jupiter.api.Test;

class SortingRulesTest {

    private final SortingRules.UsesSortParameterRule rule =
            new SortingRules.UsesSortParameterRule();

    @Test
    void shouldPassWhenSortParameterIsCorrect() {
        var openApi = createCollectionSpec(true, true, true);
        var violations = rule.validate(openApi);
        assertThat(violations).isEmpty();
    }

    @Test
    void shouldFailWhenSortParameterIsMissing() {
        var openApi = createCollectionSpec(false, false, false);
        var violations = rule.validate(openApi);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).actualValue()).contains("missing 'sort' parameter");
    }

    @Test
    void shouldFailWhenSortParameterIsNotArray() {
        var openApi = createCollectionSpec(true, false, true);
        var violations = rule.validate(openApi);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).ruleDescription()).contains("SHOULD be an array of strings");
    }

    @Test
    void shouldFailWhenDescriptionIsMissingPrefixGuidance() {
        var openApi = createCollectionSpec(true, true, false);
        var violations = rule.validate(openApi);
        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).ruleDescription()).contains("document prefix notation");
    }

    private OpenAPI createCollectionSpec(boolean hasSort, boolean isArray, boolean hasPrefixDesc) {
        var openApi = new OpenAPI();
        var paths = new Paths();
        var pathItem = new PathItem();
        var getOperation = new Operation();

        // Make it a collection endpoint (returns array)
        var response200 = new ApiResponse();
        var content = new Content();
        var mediaType = new MediaType();
        var arraySchema = new Schema<>().type("array");
        mediaType.setSchema(arraySchema);
        content.addMediaType("application/json", mediaType);
        response200.setContent(content);
        var responses = new ApiResponses();
        responses.addApiResponse("200", response200);
        getOperation.setResponses(responses);

        if (hasSort) {
            var sortParam = new QueryParameter();
            sortParam.setName("sort");
            if (isArray) {
                var schema = new ArraySchema();
                schema.setItems(new Schema<>().type("string"));
                sortParam.setSchema(schema);
            } else {
                sortParam.setSchema(new Schema<>().type("string"));
            }

            if (hasPrefixDesc) {
                sortParam.setDescription("Sort fields (prefix with - for descending)");
            } else {
                sortParam.setDescription("Sort results by field");
            }
            getOperation.setParameters(List.of(sortParam));
        }

        pathItem.setGet(getOperation);
        paths.addPathItem("/items", pathItem);
        openApi.setPaths(paths);
        return openApi;
    }
}
