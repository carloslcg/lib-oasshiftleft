package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Validation rules for error response format standards. */
public final class ErrorFormatRules {

    private ErrorFormatRules() {
        // Utility class
    }

    /**
     * Rule: All error responses (4xx, 5xx) SHOULD reference a standard Error schema.
     *
     * <p>Rationale: Consistent error format enables generic client-side error handling across all
     * error conditions.
     */
    public static final class AllErrorResponsesUseStandardSchemaRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            var errorComponentSchemas = collectStandardErrorSchemas(spec);

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (var opEntry : PathItems.operations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (operation.getResponses() == null) {
                        continue;
                    }

                    for (var respEntry : operation.getResponses().entrySet()) {
                        var statusCode = respEntry.getKey();
                        var response = respEntry.getValue();

                        if (isErrorStatusCode(statusCode)
                                && !referencesStandardErrorSchema(
                                        response, errorComponentSchemas)) {
                            violations.add(createViolation(path, method, statusCode));
                        }
                    }
                }
            }

            return violations;
        }

        private Map<Schema<?>, Boolean> collectStandardErrorSchemas(OpenAPI spec) {
            var map = new IdentityHashMap<Schema<?>, Boolean>();
            if (spec.getComponents() != null && spec.getComponents().getSchemas() != null) {
                for (var entry : spec.getComponents().getSchemas().entrySet()) {
                    if (entry.getValue() != null && isStandardErrorName(entry.getKey())) {
                        map.put(entry.getValue(), Boolean.TRUE);
                    }
                }
            }
            return map;
        }

        private boolean isStandardErrorName(String schemaName) {
            if (schemaName == null) {
                return false;
            }
            var lower = schemaName.toLowerCase();
            return lower.contains("error") || lower.contains("problem");
        }

        private boolean isErrorStatusCode(String statusCode) {
            if (statusCode == null || statusCode.equals("default")) {
                return false;
            }

            try {
                var code = Integer.parseInt(statusCode);
                return code >= 400 && code < 600;
            } catch (NumberFormatException e) {
                return false;
            }
        }

        private boolean referencesStandardErrorSchema(
                ApiResponse response, Map<Schema<?>, Boolean> errorComponentSchemas) {
            var jsonMedia = extractJsonErrorMediaType(response);
            if (jsonMedia == null || jsonMedia.getSchema() == null) {
                return false;
            }

            var schema = jsonMedia.getSchema();
            var ref = schema.get$ref();
            if (ref != null) {
                var schemaName = ref.substring(ref.lastIndexOf('/') + 1);
                return isStandardErrorName(schemaName);
            }

            return errorComponentSchemas.containsKey(schema);
        }

        private Violation createViolation(String path, String method, String statusCode) {
            return new Violation(
                    name(),
                    "Error responses (4xx, 5xx) SHOULD reference standard Error schema",
                    "paths." + path + "." + method + ".responses." + statusCode,
                    "Error response without standard schema reference",
                    "Reference to #/components/schemas/Error or similar",
                    "Add $ref to standard Error schema in components/schemas");
        }

        @Override
        public String name() {
            return "allErrorResponsesUseStandardSchema";
        }

        @Override
        public String description() {
            return "Validates that all error responses reference a standard Error schema";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Validation error responses (400, 422) SHOULD include field-level error details.
     *
     * <p>Rationale: Field-level errors support form validation UIs and provide actionable feedback
     * to API consumers.
     */
    public static final class ValidationErrorsIncludeFieldDetailsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (var opEntry : PathItems.operations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    if (operation.getResponses() == null) {
                        continue;
                    }

                    for (var validationCode : List.of("400", "422")) {
                        if (operation.getResponses().containsKey(validationCode)) {
                            var response = operation.getResponses().get(validationCode);
                            if (!hasFieldLevelErrorDetails(response)) {
                                violations.add(createViolation(path, method, validationCode));
                            }
                        }
                    }
                }
            }

            return violations;
        }

        private boolean hasFieldLevelErrorDetails(ApiResponse response) {
            var jsonMedia = extractJsonErrorMediaType(response);
            if (jsonMedia == null || jsonMedia.getSchema() == null) {
                return false;
            }
            var schema = jsonMedia.getSchema();
            if (schema.get$ref() != null) {
                return true;
            }
            var props = schema.getProperties();
            return props != null
                    && (props.containsKey("errors")
                            || props.containsKey("details")
                            || props.containsKey("violations")
                            || props.containsKey("fields"));
        }

        private Violation createViolation(String path, String method, String statusCode) {
            return new Violation(
                    name(),
                    "Validation errors (400, 422) SHOULD include field-level error details",
                    "paths." + path + "." + method + ".responses." + statusCode,
                    "Validation error response without field details",
                    "Error schema with field-level error array",
                    "Add errors array property to Error schema with field/message/code structure");
        }

        @Override
        public String name() {
            return "validationErrorsIncludeFieldDetails";
        }

        @Override
        public String description() {
            return "Validates that validation error responses include field-level details";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    private static MediaType extractJsonErrorMediaType(ApiResponse response) {
        if (response == null || response.getContent() == null) {
            return null;
        }
        var content = response.getContent();
        var problemJson = content.get("application/problem+json");
        if (problemJson != null) {
            return problemJson;
        }
        return content.get("application/json");
    }
}
