package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Schema;
import java.util.ArrayList;
import java.util.List;
import org.acme.openapi.violations.Violation;

/** Documentation validation rules. */
public final class DocumentationRules {

    private DocumentationRules() {}

    /** Validates that info object is complete. */
    public static final class InfoObjectCompleteRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            var info = spec.getInfo();
            if (info == null) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "info",
                                "null",
                                "Complete Info object",
                                "Add Info object with title, version, description, and contact"));
                return violations;
            }

            if (isEmpty(info.getTitle())) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "info.title",
                                "null or empty",
                                "API title",
                                "Add descriptive API title"));
            }

            if (isEmpty(info.getVersion())) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "info.version",
                                "null or empty",
                                "API version",
                                "Add API version (e.g., '1.0.0')"));
            }

            if (isEmpty(info.getDescription())) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "info.description",
                                "null or empty",
                                "API description",
                                "Add comprehensive API description"));
            }

            var contact = info.getContact();
            if (contact == null
                    || (isEmpty(contact.getName())
                            && isEmpty(contact.getEmail())
                            && isEmpty(contact.getUrl()))) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "info.contact",
                                "null or empty",
                                "Contact information",
                                "Add contact information (name, email, or URL)"));
            }

            return violations;
        }

        private boolean isEmpty(String value) {
            return value == null || value.trim().isEmpty();
        }

        @Override
        public String name() {
            return "infoObjectComplete";
        }

        @Override
        public String description() {
            return "Info object MUST include title, version, description, and contact";
        }
    }

    /** Validates that all operations have descriptions. */
    public static final class OperationDescriptionsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();
                if (pathItem == null) {
                    continue;
                }

                violations.addAll(checkOperation(path, "get", pathItem.getGet()));
                violations.addAll(checkOperation(path, "post", pathItem.getPost()));
                violations.addAll(checkOperation(path, "put", pathItem.getPut()));
                violations.addAll(checkOperation(path, "delete", pathItem.getDelete()));
                violations.addAll(checkOperation(path, "patch", pathItem.getPatch()));
            }

            return violations;
        }

        private List<Violation> checkOperation(String path, String method, Operation operation) {
            var violations = new ArrayList<Violation>();

            if (operation == null) {
                return violations;
            }

            var location = "paths." + path + "." + method;

            if (isEmpty(operation.getSummary()) && isEmpty(operation.getDescription())) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                location,
                                "No summary or description",
                                "Summary and/or description",
                                "Add summary and description to operation"));
            }

            return violations;
        }

        private boolean isEmpty(String value) {
            return value == null || value.trim().isEmpty();
        }

        @Override
        public String name() {
            return "allOperationsHaveDescriptions";
        }

        @Override
        public String description() {
            return "All operations MUST have summary and/or description";
        }
    }

    /** Validates that all operations have operationId. */
    public static final class AllOperationsHaveOperationIdRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();
                if (pathItem == null) {
                    continue;
                }

                violations.addAll(checkOperation(path, "get", pathItem.getGet()));
                violations.addAll(checkOperation(path, "post", pathItem.getPost()));
                violations.addAll(checkOperation(path, "put", pathItem.getPut()));
                violations.addAll(checkOperation(path, "delete", pathItem.getDelete()));
                violations.addAll(checkOperation(path, "patch", pathItem.getPatch()));
            }

            return violations;
        }

        private List<Violation> checkOperation(String path, String method, Operation operation) {
            var violations = new ArrayList<Violation>();

            if (operation == null) {
                return violations;
            }

            var location = "paths." + path + "." + method;

            if (isEmpty(operation.getOperationId())) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                location + ".operationId",
                                "Missing operationId",
                                "Unique operationId for SDK method naming",
                                "Add operationId (e.g., 'getUserById', 'createUser')"));
            }

            return violations;
        }

        private boolean isEmpty(String value) {
            return value == null || value.trim().isEmpty();
        }

        @Override
        public String name() {
            return "allOperationsHaveOperationId";
        }

        @Override
        public String description() {
            return "All operations SHOULD have operationId for SDK method naming";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /** Validates that all operations include examples. */
    public static final class AllOperationsIncludeExamplesRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();
                if (pathItem == null) {
                    continue;
                }

                violations.addAll(checkOperation(path, "get", pathItem.getGet()));
                violations.addAll(checkOperation(path, "post", pathItem.getPost()));
                violations.addAll(checkOperation(path, "put", pathItem.getPut()));
                violations.addAll(checkOperation(path, "delete", pathItem.getDelete()));
                violations.addAll(checkOperation(path, "patch", pathItem.getPatch()));
            }

            return violations;
        }

        private List<Violation> checkOperation(String path, String method, Operation operation) {
            var violations = new ArrayList<Violation>();

            if (operation == null) {
                return violations;
            }

            var location = "paths." + path + "." + method;

            // Check request body examples
            if (operation.getRequestBody() != null
                    && !hasExamples(operation.getRequestBody().getContent())) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                location + ".requestBody",
                                "Missing request examples",
                                "Request body examples",
                                "Add examples to request body content"));
            }

            // Check response examples
            if (operation.getResponses() != null) {
                for (var respEntry : operation.getResponses().entrySet()) {
                    var statusCode = respEntry.getKey();
                    var response = respEntry.getValue();

                    if (response != null
                            && response.getContent() != null
                            && !hasExamples(response.getContent())) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        location + ".responses." + statusCode,
                                        "Missing response examples",
                                        "Response examples",
                                        "Add examples to response content"));
                    }
                }
            }

            return violations;
        }

        private boolean hasExamples(Content content) {
            if (content == null) {
                return false;
            }

            for (var mediaType : content.values()) {
                if (mediaType.getExamples() != null && !mediaType.getExamples().isEmpty()) {
                    return true;
                }
                if (mediaType.getExample() != null) {
                    return true;
                }
            }

            return false;
        }

        @Override
        public String name() {
            return "allOperationsIncludeExamples";
        }

        @Override
        public String description() {
            return "All operations SHOULD include request/response examples";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /** Validates that all schema properties have descriptions. */
    public static final class AllSchemaPropertiesHaveDescriptionsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getComponents() == null || spec.getComponents().getSchemas() == null) {
                return violations;
            }

            var schemas = spec.getComponents().getSchemas();

            for (var schemaEntry : schemas.entrySet()) {
                var schemaName = schemaEntry.getKey();
                var schema = (Schema<?>) schemaEntry.getValue();

                if (schema != null && schema.getProperties() != null) {
                    for (var propEntry : schema.getProperties().entrySet()) {
                        var propName = propEntry.getKey();
                        var propSchema = (Schema<?>) propEntry.getValue();

                        if (propSchema != null && isEmpty(propSchema.getDescription())) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            "components.schemas."
                                                    + schemaName
                                                    + ".properties."
                                                    + propName,
                                            "Missing property description",
                                            "Description explaining property purpose and constraints",
                                            "Add description to property"));
                        }
                    }
                }
            }

            return violations;
        }

        private boolean isEmpty(String value) {
            return value == null || value.trim().isEmpty();
        }

        @Override
        public String name() {
            return "allSchemaPropertiesHaveDescriptions";
        }

        @Override
        public String description() {
            return "All schema properties MUST have descriptions";
        }
    }

    /**
     * Validates that all parameters in paths and components include examples (Inditex
     * paths-param-examples / components-param-examples).
     */
    public static final class AllParametersIncludeExamplesRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() != null) {
                for (var pathEntry : spec.getPaths().entrySet()) {
                    var path = pathEntry.getKey();
                    for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                        var method = opEntry.getKey();
                        var operation = opEntry.getValue();
                        if (operation.getParameters() == null) {
                            continue;
                        }
                        for (var param : operation.getParameters()) {
                            if (param.getExample() == null
                                    && (param.getExamples() == null
                                            || param.getExamples().isEmpty())
                                    && (param.getSchema() == null
                                            || param.getSchema().getExample() == null)) {
                                violations.add(
                                        new Violation(
                                                name(),
                                                description(),
                                                "paths."
                                                        + path
                                                        + "."
                                                        + method
                                                        + ".parameters."
                                                        + param.getName(),
                                                "Missing parameter example",
                                                "Parameter example or examples",
                                                "Add example to parameter '"
                                                        + param.getName()
                                                        + "'"));
                            }
                        }
                    }
                }
            }

            if (spec.getComponents() != null && spec.getComponents().getParameters() != null) {
                for (var entry : spec.getComponents().getParameters().entrySet()) {
                    var paramName = entry.getKey();
                    var param = entry.getValue();
                    if (param.getExample() == null
                            && (param.getExamples() == null || param.getExamples().isEmpty())
                            && (param.getSchema() == null
                                    || param.getSchema().getExample() == null)) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.parameters." + paramName,
                                        "Missing component parameter example",
                                        "Parameter example or examples",
                                        "Add example to component parameter '" + paramName + "'"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "allParametersIncludeExamples";
        }

        @Override
        public String description() {
            return "All parameters SHOULD include examples";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Validates that all schema properties include examples (Inditex ensure-properties-examples).
     */
    public static final class AllSchemaPropertiesIncludeExamplesRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSchemas() == null) {
                return violations;
            }

            for (var schemaEntry : spec.getComponents().getSchemas().entrySet()) {
                var schemaName = schemaEntry.getKey();
                var schema = (Schema<?>) schemaEntry.getValue();
                if (schema == null || schema.getProperties() == null) {
                    continue;
                }
                for (var propEntry : schema.getProperties().entrySet()) {
                    var propName = propEntry.getKey();
                    var propSchema = (Schema<?>) propEntry.getValue();
                    if (propSchema == null
                            || propSchema.get$ref() != null
                            || Schemas.hasType(propSchema, "object")
                            || Schemas.hasType(propSchema, "array")) {
                        continue;
                    }
                    if (propSchema.getExample() == null
                            && (propSchema.getExamples() == null
                                    || propSchema.getExamples().isEmpty())) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.schemas."
                                                + schemaName
                                                + ".properties."
                                                + propName,
                                        "Missing property example",
                                        "Example value for property '" + propName + "'",
                                        "Add example to property '" + propName + "'"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "allSchemaPropertiesIncludeExamples";
        }

        @Override
        public String description() {
            return "All primitive schema properties SHOULD include examples";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
