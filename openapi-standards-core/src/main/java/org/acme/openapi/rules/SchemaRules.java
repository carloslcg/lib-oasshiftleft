package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.acme.openapi.violations.Violation;

/** Validation rules for schema modeling standards. */
public final class SchemaRules {

    private SchemaRules() {
        // Utility class
    }

    /**
     * Rule: All schemas MUST be defined globally in components/schemas, not inline.
     *
     * <p>Rationale: Global schema definitions enable SDK generation with proper type names, improve
     * maintainability, and ensure consistency across endpoints.
     */
    public static final class NoInlineSchemasRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (var opEntry : getOperations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    // Check request body for inline schemas
                    if (hasInlineSchemaInRequestBody(operation)) {
                        violations.add(
                                createViolation(path, method, "requestBody", "Request body"));
                    }

                    // Check response schemas
                    if (operation.getResponses() != null) {
                        for (var respEntry : operation.getResponses().entrySet()) {
                            var statusCode = respEntry.getKey();
                            var response = respEntry.getValue();

                            if (hasInlineSchemaInResponse(response)) {
                                violations.add(
                                        createViolation(
                                                path,
                                                method,
                                                "responses." + statusCode,
                                                "Response " + statusCode));
                            }
                        }
                    }

                    // Check parameters for inline schemas
                    if (operation.getParameters() != null) {
                        for (var i = 0; i < operation.getParameters().size(); i++) {
                            var param = operation.getParameters().get(i);
                            if (hasInlineSchemaInParameter(param)) {
                                violations.add(
                                        createViolation(
                                                path,
                                                method,
                                                "parameters[" + i + "]",
                                                "Parameter " + param.getName()));
                            }
                        }
                    }
                }
            }

            return violations;
        }

        private Map<String, Operation> getOperations(PathItem pathItem) {
            return Map.of(
                    "get", pathItem.getGet() != null ? pathItem.getGet() : new Operation(),
                    "post", pathItem.getPost() != null ? pathItem.getPost() : new Operation(),
                    "put", pathItem.getPut() != null ? pathItem.getPut() : new Operation(),
                    "patch", pathItem.getPatch() != null ? pathItem.getPatch() : new Operation(),
                    "delete",
                            pathItem.getDelete() != null ? pathItem.getDelete() : new Operation());
        }

        private boolean hasInlineSchemaInRequestBody(Operation operation) {
            var requestBody = operation.getRequestBody();
            if (requestBody == null || requestBody.getContent() == null) {
                return false;
            }

            for (var mediaType : requestBody.getContent().values()) {
                if (isInlineSchema(mediaType.getSchema())) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasInlineSchemaInResponse(ApiResponse response) {
            if (response.getContent() == null) {
                return false;
            }

            for (var mediaType : response.getContent().values()) {
                if (isInlineSchema(mediaType.getSchema())) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasInlineSchemaInParameter(Parameter param) {
            return param.getSchema() != null && isInlineSchema(param.getSchema());
        }

        private boolean isInlineSchema(Schema<?> schema) {
            if (schema == null) {
                return false;
            }

            // Schema is considered inline if it has no $ref and defines type/properties
            var ref = schema.get$ref();
            if (ref != null) {
                return false; // Has $ref, not inline
            }

            // Check if it's a complex schema (object with properties, array with items, etc.)
            return (schema.getType() != null && schema.getType().equals("object"))
                    || (schema.getType() != null && schema.getType().equals("array"))
                    || schema.getProperties() != null;
        }

        private Violation createViolation(
                String path, String method, String location, String context) {
            return new Violation(
                    name(),
                    "Schemas MUST be defined globally in components/schemas, not inline",
                    "paths." + path + "." + method + "." + location,
                    context + " uses inline schema",
                    "Reference to schema in components/schemas",
                    "Move schema to components/schemas and use $ref");
        }

        @Override
        public String name() {
            return "noInlineSchemas";
        }

        @Override
        public String description() {
            return "Validates that all schemas are defined globally in components/schemas";
        }
    }

    /**
     * Rule: All schemas in components/schemas MUST have unique, meaningful names.
     *
     * <p>Rationale: Unique schema names enable proper type generation in SDKs and prevent naming
     * conflicts.
     */
    public static final class AllSchemasNamedRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getComponents() == null || spec.getComponents().getSchemas() == null) {
                // No schemas defined - not a violation, just an empty spec
                return violations;
            }

            var schemas = spec.getComponents().getSchemas();

            for (var entry : schemas.entrySet()) {
                var schemaName = entry.getKey();

                // Check for generic/non-meaningful names
                if (!isMeaningfulName(schemaName)) {
                    violations.add(createViolation(schemaName));
                }
            }

            return violations;
        }

        private boolean isMeaningfulName(String name) {
            if (name == null || name.isEmpty()) {
                return false;
            }

            // Generic names to avoid
            var lowerName = name.toLowerCase();
            return !lowerName.equals("schema")
                    && !lowerName.equals("object")
                    && !lowerName.equals("model")
                    && !lowerName.equals("data")
                    && !lowerName.equals("response")
                    && !lowerName.equals("request")
                    && !lowerName.matches("schema\\d+")
                    && !lowerName.matches("object\\d+");
        }

        private Violation createViolation(String schemaName) {
            return new Violation(
                    name(),
                    "Schema names MUST be unique and meaningful (avoid generic names)",
                    "components.schemas." + schemaName,
                    "Generic schema name: " + schemaName,
                    "Meaningful, domain-specific name (e.g., User, Product, Order)",
                    "Rename schema to describe its domain entity");
        }

        @Override
        public String name() {
            return "allSchemasNamed";
        }

        @Override
        public String description() {
            return "Validates that all schemas have unique, meaningful names";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
