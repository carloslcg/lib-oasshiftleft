package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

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
                for (var opEntry : PathItems.operations(entry.getValue()).entrySet()) {
                    violations.addAll(checkOperation(path, opEntry.getKey(), opEntry.getValue()));
                }
            }

            return violations;
        }

        private List<Violation> checkOperation(String path, String method, Operation operation) {
            var violations = new ArrayList<Violation>();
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
                for (var opEntry : PathItems.operations(entry.getValue()).entrySet()) {
                    violations.addAll(checkOperation(path, opEntry.getKey(), opEntry.getValue()));
                }
            }

            return violations;
        }

        private List<Violation> checkOperation(String path, String method, Operation operation) {
            var violations = new ArrayList<Violation>();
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
                for (var opEntry : PathItems.operations(entry.getValue()).entrySet()) {
                    violations.addAll(checkOperation(path, opEntry.getKey(), opEntry.getValue()));
                }
            }

            return violations;
        }

        private List<Violation> checkOperation(String path, String method, Operation operation) {
            var violations = new ArrayList<Violation>();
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
                            if (!hasParameterExample(param)) {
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
                    if (!hasParameterExample(entry.getValue())) {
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

        private boolean hasParameterExample(Parameter param) {
            return param != null
                    && (isNonBlankExample(param.getExample())
                            || (param.getExamples() != null && !param.getExamples().isEmpty())
                            || (param.getSchema() != null
                                    && isNonBlankExample(param.getSchema().getExample())));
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
                    if (!isNonBlankExample(propSchema.getExample())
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

    private static boolean isNonBlankExample(Object example) {
        if (example == null) {
            return false;
        }
        return !(example instanceof String s && s.isBlank());
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * Rule: {@code operationId} values SHOULD use {@code camelCase} and avoid transport or version
     * suffixes ({@code Post}, {@code Get}, {@code Rest}, {@code Api}, {@code V1}).
     */
    public static final class OperationIdsFollowCanonicalNamingRule implements ValidationRule {

        private static final Pattern CAMEL_CASE_OP_ID = Pattern.compile("^[a-z][a-zA-Z0-9]*$");
        private static final Pattern FORBIDDEN_SUFFIX =
                Pattern.compile(".*(Get|Post|Put|Patch|Delete|Rest|Api|V\\d+)$");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                    var method = opEntry.getKey();
                    var op = opEntry.getValue();
                    var opId = op.getOperationId();
                    if (isEmpty(opId)) {
                        continue;
                    }
                    var location = "paths." + path + "." + method + ".operationId";
                    if (!CAMEL_CASE_OP_ID.matcher(opId).matches()
                            || FORBIDDEN_SUFFIX.matcher(opId).matches()) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        location,
                                        opId,
                                        "camelCase verbNoun without transport/version suffix (e.g., listUsers, createUser)",
                                        "Rename operationId '"
                                                + opId
                                                + "' to canonical camelCase without HTTP/Rest/Api/V1 suffixes"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "operationIdsFollowCanonicalNaming";
        }

        @Override
        public String description() {
            return "Operation IDs SHOULD use canonical camelCase without transport or version suffixes";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Global {@code tags} SHOULD be declared in {@code PascalCase} with descriptions, and
     * every operation's {@code tags} SHOULD be non-empty and declared globally.
     */
    public static final class TagsAreDeclaredAndPascalCaseRule implements ValidationRule {

        private static final Pattern PASCAL_CASE_TAG = Pattern.compile("^[A-Z][a-zA-Z0-9]*$");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            var declaredTags = new HashSet<String>();

            if (spec.getTags() == null || spec.getTags().isEmpty()) {
                if (spec.getPaths() != null && !spec.getPaths().isEmpty()) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "tags",
                                    "Missing global tags",
                                    "Global tags list in PascalCase with descriptions",
                                    "Declare global tags in PascalCase with descriptions"));
                }
            } else {
                for (var tag : spec.getTags()) {
                    if (tag == null || isEmpty(tag.getName())) {
                        continue;
                    }
                    var tagName = tag.getName();
                    declaredTags.add(tagName);
                    if (!PASCAL_CASE_TAG.matcher(tagName).matches()
                            || isEmpty(tag.getDescription())) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "tags." + tagName,
                                        tagName,
                                        "PascalCase tag name with non-empty description",
                                        "Use PascalCase for tag '"
                                                + tagName
                                                + "' and provide a description"));
                    }
                }
            }

            if (spec.getPaths() != null) {
                for (var pathEntry : spec.getPaths().entrySet()) {
                    var path = pathEntry.getKey();
                    for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                        var method = opEntry.getKey();
                        var op = opEntry.getValue();
                        var location = "paths." + path + "." + method + ".tags";
                        if (op.getTags() == null || op.getTags().isEmpty()) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            location,
                                            "Operation missing tags",
                                            "Non-empty tags referencing global tags",
                                            "Assign at least one declared global tag to operation"));
                        } else {
                            for (var opTag : op.getTags()) {
                                if (!declaredTags.contains(opTag)) {
                                    violations.add(
                                            new Violation(
                                                    name(),
                                                    description(),
                                                    location,
                                                    opTag,
                                                    "Tag declared in root tags list",
                                                    "Declare tag '"
                                                            + opTag
                                                            + "' in global tags section"));
                                }
                            }
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "tagsAreDeclaredAndPascalCase";
        }

        @Override
        public String description() {
            return "Global tags SHOULD use PascalCase with descriptions and all operation tags SHOULD be declared globally";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
