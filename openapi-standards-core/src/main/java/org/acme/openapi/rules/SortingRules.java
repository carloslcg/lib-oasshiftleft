package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Validation rules for sorting standards in collection endpoints. */
public final class SortingRules {

    private SortingRules() {}

    /**
     * Rule: Collection endpoints SHOULD use a 'sort' query parameter.
     *
     * <p>Rationale: Consistent sorting parameters improve developer experience and enable
     * predictable API behavior.
     */
    public static final class UsesSortParameterRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem.getGet() != null) {
                                    checkSorting(path, pathItem.getGet(), violations);
                                }
                            });

            return violations;
        }

        private void checkSorting(String path, Operation operation, List<Violation> violations) {
            // Check if this is a collection endpoint (returns array)
            if (!isCollectionEndpoint(operation)) {
                return;
            }

            // Look for 'sort' parameter
            var params = operation.getParameters();
            var sortParam =
                    params == null
                            ? null
                            : params.stream()
                                    .filter(
                                            p ->
                                                    "sort".equalsIgnoreCase(p.getName())
                                                            && "query".equals(p.getIn()))
                                    .findFirst()
                                    .orElse(null);

            if (sortParam == null) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "paths." + path + ".get",
                                "Collection endpoint missing 'sort' parameter",
                                "Add 'sort' query parameter",
                                "Add query parameter: sort (array of strings)"));
                return;
            }

            // Validate 'sort' parameter structure (SHOULD be array of strings)
            var schema = sortParam.getSchema();
            var isCorrectType =
                    schema != null
                            && "array".equals(schema.getType())
                            && schema.getItems() != null
                            && "string".equals(schema.getItems().getType());

            if (!isCorrectType) {
                violations.add(
                        new Violation(
                                name(),
                                "Sorting 'sort' parameter SHOULD be an array of strings",
                                "paths." + path + ".get.parameters.sort",
                                "Invalid 'sort' parameter schema",
                                "type: array, items: { type: string }",
                                "Update 'sort' parameter to use array of strings for field names"));
            }

            // Validate description mentions prefix notation
            var description = sortParam.getDescription();
            var mentionsPrefix =
                    description != null
                            && (description.contains("-")
                                    || description.toLowerCase().contains("descending"));

            if (!mentionsPrefix) {
                violations.add(
                        new Violation(
                                name(),
                                "Sorting 'sort' parameter SHOULD document prefix notation",
                                "paths." + path + ".get.parameters.sort.description",
                                "Description missing prefix notation guidance",
                                "Description mentioning '-' prefix for descending sort",
                                "Add guidance to 'sort' description (e.g., 'prefix with - for descending')"));
            }
        }

        private boolean isCollectionEndpoint(Operation operation) {
            if (operation.getResponses() == null) {
                return false;
            }

            var response200 = operation.getResponses().get("200");
            if (response200 == null || response200.getContent() == null) {
                return false;
            }

            var jsonContent = response200.getContent().get("application/json");
            if (jsonContent == null || jsonContent.getSchema() == null) {
                return false;
            }

            return "array".equals(jsonContent.getSchema().getType());
        }

        @Override
        public String name() {
            return "usesSortParameter";
        }

        @Override
        public String description() {
            return "Collection endpoints SHOULD use 'sort' query parameter with field names";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
