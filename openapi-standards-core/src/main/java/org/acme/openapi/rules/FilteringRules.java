package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.acme.openapi.violations.Violation;

/**
 * Validation rules for query parameter filtering documentation and standards.
 *
 * <p>Collection endpoints often support filtering via query parameters. Proper documentation
 * ensures client developers understand available filters and their expected behavior.
 */
public final class FilteringRules {

    private FilteringRules() {}

    /** Common filter parameter names used in REST APIs. */
    private static final Set<String> FILTER_PARAMETER_NAMES =
            Set.of(
                    "filter",
                    "q",
                    "query",
                    "search",
                    "where",
                    "status",
                    "type",
                    "category",
                    "tag",
                    "id",
                    "name",
                    "email",
                    "createdAt",
                    "updatedAt",
                    "startDate",
                    "endDate",
                    "minPrice",
                    "maxPrice",
                    "isActive",
                    "isDeleted");

    /**
     * Validates that filterable query parameters are documented with descriptions.
     *
     * <p><strong>Requirement Level</strong>: SHOULD (Strong recommendation)
     *
     * <p><strong>Rationale</strong>: Filter parameters without descriptions create poor developer
     * experience. Documentation should explain:
     *
     * <ul>
     *   <li>What fields can be filtered
     *   <li>Filter syntax and operators
     *   <li>Examples of valid filter values
     *   <li>Whether filters support wildcards or partial matches
     * </ul>
     *
     * <p><strong>Violation Example</strong>:
     *
     * <pre>{@code
     * /users:
     *   get:
     *     parameters:
     *       - name: status
     *         in: query
     *         schema:
     *           type: string
     *         # Missing description - VIOLATION
     * }</pre>
     *
     * <p><strong>Compliant Example</strong>:
     *
     * <pre>{@code
     * /users:
     *   get:
     *     parameters:
     *       - name: status
     *         in: query
     *         description: "Filter users by account status. Supports: active, inactive, suspended"
     *         schema:
     *           type: string
     *           enum: [active, inactive, suspended]
     * }</pre>
     *
     * @see <a href="https://cloud.google.com/apis/design/design_patterns#list_filtering">Google API
     *     Design: List Filtering</a>
     */
    public static final class AllFilterParametersDocumentedRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach(
                            (path, pathItem) -> {
                                if (pathItem == null) {
                                    return;
                                }

                                // Only check GET operations on collection endpoints
                                var getOperation = pathItem.getGet();
                                if (getOperation == null
                                        || !isCollectionEndpoint(path, getOperation)) {
                                    return;
                                }

                                validateFilterParameters(path, getOperation, violations);
                            });

            return violations;
        }

        private boolean isCollectionEndpoint(String path, Operation operation) {
            // Collection endpoints typically:
            // 1. Don't have path parameters (e.g., /users not /users/{id})
            // 2. Return arrays in 200 responses
            var hasNoPathParams = !path.contains("{");

            if (!hasNoPathParams) {
                return false;
            }

            // Check if 200 response indicates array
            var response200 =
                    operation.getResponses() != null ? operation.getResponses().get("200") : null;

            if (response200 == null || response200.getContent() == null) {
                return false;
            }

            // Check if any content type suggests array response
            return response200.getContent().values().stream()
                    .anyMatch(
                            mediaType -> {
                                if (mediaType.getSchema() == null) {
                                    return false;
                                }
                                return "array".equals(mediaType.getSchema().getType());
                            });
        }

        private void validateFilterParameters(
                String path, Operation operation, List<Violation> violations) {
            var parameters = operation.getParameters();
            if (parameters == null || parameters.isEmpty()) {
                return;
            }

            for (var parameter : parameters) {
                if (parameter == null || !"query".equals(parameter.getIn())) {
                    continue;
                }

                // Check if this looks like a filter parameter
                var paramName = parameter.getName();
                if (!isLikelyFilterParameter(paramName)) {
                    continue;
                }

                // Validate it has a description
                var description = parameter.getDescription();
                if (description == null || description.trim().isEmpty()) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    String.format(
                                            "paths.%s.get.parameters[?(@.name=='%s')]",
                                            path, paramName),
                                    String.format(
                                            "Filter parameter '%s' without description", paramName),
                                    String.format(
                                            "description: \"Filter by %s. Example: ...\"",
                                            paramName),
                                    String.format(
                                            "Add description explaining how '%s' filter works. "
                                                    + "Include: acceptable values, filter syntax, examples, and whether partial matches are supported.",
                                            paramName)));
                }
            }
        }

        private boolean isLikelyFilterParameter(String paramName) {
            if (paramName == null) {
                return false;
            }

            var lowerName = paramName.toLowerCase();

            // Exact match with known filter names
            if (FILTER_PARAMETER_NAMES.contains(paramName)
                    || FILTER_PARAMETER_NAMES.contains(lowerName)) {
                return true;
            }

            // Pagination/sorting params are NOT filters
            if (lowerName.matches("limit|offset|page|size|sort|order|orderby")) {
                return false;
            }

            // Parameters ending with common suffixes
            if (lowerName.matches(
                    ".*(filter|status|type|state|category|tag|min|max|from|to|start|end|before|after|since|until)")) {
                return true;
            }

            // Boolean-like filter parameters
            return lowerName.matches("is[A-Z].*|has[A-Z].*|show[A-Z].*");
        }

        @Override
        public String name() {
            return "allFilterParametersDocumented";
        }

        @Override
        public String description() {
            return "Filter parameters in collection endpoints SHOULD have descriptions explaining their behavior";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
