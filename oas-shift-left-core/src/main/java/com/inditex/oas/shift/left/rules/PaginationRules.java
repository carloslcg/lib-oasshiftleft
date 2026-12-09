package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.ArrayList;
import java.util.List;

/** Pagination standards validation rules for collection endpoints. */
public final class PaginationRules {

    private PaginationRules() {}

    /**
     * Rule: Collection endpoints SHOULD support pagination via offset/cursor parameters.
     *
     * <p>GET operations returning arrays should include pagination parameters to prevent large
     * response payloads and improve performance.
     */
    public static final class CollectionsSupportPaginationRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem != null && pathItem.getGet() != null) {
                            checkCollectionPagination(path, pathItem.getGet(), violations);
                        }
                    });

            return violations;
        }

        private void checkCollectionPagination(
                String path, Operation operation, List<Violation> violations) {
            // Check if this is a collection endpoint (returns array)
            if (!isCollectionEndpoint(operation)) {
                return;
            }

            // Check for pagination parameters
            var params = operation.getParameters();
            if (params == null || params.isEmpty()) {
                violations.add(
                        new Violation(
                                "collectionsSupportPagination",
                                "Collection endpoints SHOULD support pagination",
                                "paths." + path + ".get",
                                null,
                                "No pagination parameters",
                                "Add limit/offset or cursor parameters",
                                "Add query parameters: limit (integer), offset/cursor (string/integer)"));
                return;
            }

            // Look for pagination parameters (limit, offset, cursor, page, pageSize)
            var hasLimit = params.stream().anyMatch(p -> isPaginationParam(p, "limit"));
            var hasOffset = params.stream().anyMatch(p -> isPaginationParam(p, "offset"));
            var hasCursor = params.stream().anyMatch(p -> isPaginationParam(p, "cursor"));
            var hasPage = params.stream().anyMatch(p -> isPaginationParam(p, "page"));
            var hasPageSize = params.stream().anyMatch(p -> isPaginationParam(p, "pageSize"));

            if (!hasLimit && !hasPageSize) {
                violations.add(
                        new Violation(
                                "collectionsSupportPagination",
                                "Collection endpoints SHOULD include limit or pageSize parameter",
                                "paths." + path + ".get",
                                null,
                                "Missing limit/pageSize parameter",
                                "Add limit or pageSize parameter",
                                "Add query parameter: limit or pageSize (integer)"));
            }

            if (!hasOffset && !hasCursor && !hasPage) {
                violations.add(
                        new Violation(
                                "collectionsSupportPagination",
                                "Collection endpoints SHOULD include offset, cursor, or page parameter",
                                "paths." + path + ".get",
                                null,
                                "Missing pagination position parameter",
                                "Add offset, cursor, or page parameter",
                                "Add query parameter: offset/cursor/page"));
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

            return Schemas.isCollectionSchema(jsonContent.getSchema());
        }

        private boolean isPaginationParam(Parameter param, String expectedName) {
            if (param.getName() == null) {
                return false;
            }
            return param.getName().equalsIgnoreCase(expectedName) && "query".equals(param.getIn());
        }

        @Override
        public String name() {
            return "collectionsSupportPagination";
        }
    }

    /**
     * Rule: Pagination limit MUST have a maximum value to prevent resource exhaustion.
     *
     * <p>The limit/pageSize parameter should have a maximum value defined to prevent clients from
     * requesting excessively large result sets.
     */
    public static final class LimitHasMaximumValueRule implements ValidationRule {

        private final int maxAllowed;

        public LimitHasMaximumValueRule(int maxAllowed) {
            this.maxAllowed = maxAllowed;
        }

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem != null && pathItem.getGet() != null) {
                            checkLimitMaximum(path, pathItem.getGet(), violations);
                        }
                    });

            return violations;
        }

        private void checkLimitMaximum(
                String path, Operation operation, List<Violation> violations) {
            if (operation.getParameters() == null) {
                return;
            }

            for (var param : operation.getParameters()) {
                if (isLimitParameter(param)) {
                    checkMaximum(path, param, violations);
                }
            }
        }

        private boolean isLimitParameter(Parameter param) {
            if (param.getName() == null || !"query".equals(param.getIn())) {
                return false;
            }
            var name = param.getName().toLowerCase();
            return name.equals("limit") || name.equals("pagesize") || name.equals("perpage");
        }

        private void checkMaximum(String path, Parameter param, List<Violation> violations) {
            var schema = param.getSchema();
            if (schema == null) {
                violations.add(
                        new Violation(
                                "limitHasMaximumValue",
                                "Pagination limit parameters MUST have schema with maximum value",
                                "paths." + path + ".get.parameters." + param.getName(),
                                null,
                                "No schema defined",
                                "Schema with maximum: " + maxAllowed,
                                "Add schema with type: integer, maximum: " + maxAllowed));
                return;
            }

            if (schema.getMaximum() == null) {
                violations.add(
                        new Violation(
                                "limitHasMaximumValue",
                                "Pagination limit parameters MUST have maximum value",
                                "paths." + path + ".get.parameters." + param.getName(),
                                null,
                                "No maximum defined",
                                "maximum: " + maxAllowed,
                                "Add maximum: " + maxAllowed + " to schema"));
            } else if (schema.getMaximum().intValue() > maxAllowed) {
                violations.add(
                        new Violation(
                                "limitHasMaximumValue",
                                "Pagination limit maximum exceeds recommended value",
                                "paths." + path + ".get.parameters." + param.getName(),
                                null,
                                "maximum: " + schema.getMaximum().intValue(),
                                "maximum: " + maxAllowed,
                                "Reduce maximum to " + maxAllowed + " or lower"));
            }
        }

        @Override
        public String name() {
            return "limitHasMaximumValue";
        }
    }

    /**
     * Rule: Cursor-based pagination SHOULD include nextCursor in response.
     *
     * <p>Rationale: nextCursor enables efficient navigation to the subsequent page of results.
     */
    public static final class CursorPaginationIncludesNextCursorRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem != null && pathItem.getGet() != null) {
                            checkCursorMetadata(path, pathItem.getGet(), violations);
                        }
                    });

            return violations;
        }

        private void checkCursorMetadata(
                String path, Operation operation, List<Violation> violations) {
            if (!hasQueryParam(operation, "cursor")) {
                return; // Not a cursor-based paginated endpoint
            }

            var schema = getResponseSchema(operation);
            if (schema == null) {
                return;
            }

            var props = schema.getProperties();
            if (!hasMetadataProperty(props, "nextCursor")) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "paths." + path + ".get.responses.200.content",
                                "Cursor-based pagination missing 'nextCursor' in response",
                                "Schema with 'nextCursor' property",
                                "Add 'nextCursor' field to response metadata for cursor-based navigation"));
            }
        }

        @Override
        public String name() {
            return "cursorPaginationIncludesNextCursor";
        }

        @Override
        public String description() {
            return "Cursor-based pagination SHOULD include nextCursor in response";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Offset-based pagination SHOULD include total count in response.
     *
     * <p>Rationale: total count enables clients to understand the dataset size and build navigation
     * UI.
     */
    public static final class OffsetPaginationIncludesTotalRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem != null && pathItem.getGet() != null) {
                            checkOffsetMetadata(path, pathItem.getGet(), violations);
                        }
                    });

            return violations;
        }

        private void checkOffsetMetadata(
                String path, Operation operation, List<Violation> violations) {
            if (!hasQueryParam(operation, "offset")) {
                return; // Not an offset-based paginated endpoint
            }

            var schema = getResponseSchema(operation);
            if (schema == null) {
                return;
            }

            var props = schema.getProperties();
            var hasTotal =
                    hasMetadataProperty(props, "total") || hasMetadataProperty(props, "totalCount");

            if (!hasTotal) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "paths." + path + ".get.responses.200.content",
                                "Offset-based pagination missing total count in response",
                                "Schema with 'total' or 'totalCount' property",
                                "Add 'total' field to response metadata to inform clients about dataset size"));
            }
        }

        @Override
        public String name() {
            return "offsetPaginationIncludesTotal";
        }

        @Override
        public String description() {
            return "Offset-based pagination SHOULD include total count in response";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    private static boolean hasMetadataProperty(java.util.Map<String, Schema> props, String key) {
        if (props == null) {
            return false;
        }
        if (props.containsKey(key)) {
            return true;
        }
        var paginationProp = props.get("pagination");
        return paginationProp != null
                && paginationProp.getProperties() != null
                && paginationProp.getProperties().containsKey(key);
    }

    private static boolean hasQueryParam(Operation operation, String name) {
        if (operation.getParameters() == null) return false;
        return operation.getParameters().stream()
                .anyMatch(p -> name.equalsIgnoreCase(p.getName()) && "query".equals(p.getIn()));
    }

    private static Schema<?> getResponseSchema(Operation operation) {
        if (operation.getResponses() == null) return null;
        var response200 = operation.getResponses().get("200");
        if (response200 == null || response200.getContent() == null) return null;
        var jsonContent = response200.getContent().get("application/json");
        return jsonContent != null ? jsonContent.getSchema() : null;
    }

    /**
     * Rule: Collection GET 200 responses SHOULD NOT return a root-level array; they SHOULD wrap
     * items in an object under a {@code data} array property (Inditex pagination envelope).
     */
    public static final class CollectionResponsesWrapDataArrayRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) -> {
                        if (pathItem != null && pathItem.getGet() != null) {
                            var schema = getResponseSchema(pathItem.getGet());
                            if (Schemas.hasType(schema, "array")) {
                                violations.add(
                                        new Violation(
                                                name(),
                                                description(),
                                                "paths." + path + ".get.responses.200.content",
                                                "Root-level array response schema",
                                                "Object schema wrapping items under 'data' array property",
                                                "Wrap collection array inside an object with 'data' and 'pagination' properties"));
                            }
                        }
                    });

            return violations;
        }

        @Override
        public String name() {
            return "collectionResponsesWrapDataArray";
        }

        @Override
        public String description() {
            return "Collection GET responses SHOULD wrap items in an object under a 'data' array property";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
