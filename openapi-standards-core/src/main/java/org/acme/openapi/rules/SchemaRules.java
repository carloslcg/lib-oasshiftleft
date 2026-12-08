package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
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

            var componentSchemas = new IdentityHashMap<Schema<?>, Boolean>();
            if (spec.getComponents() != null && spec.getComponents().getSchemas() != null) {
                for (var s : spec.getComponents().getSchemas().values()) {
                    if (s != null) {
                        componentSchemas.put(s, Boolean.TRUE);
                    }
                }
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();

                for (var opEntry : PathItems.operations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();

                    // Check request body for inline schemas
                    if (hasInlineSchemaInRequestBody(operation, componentSchemas)) {
                        violations.add(
                                createViolation(path, method, "requestBody", "Request body"));
                    }

                    // Check response schemas
                    if (operation.getResponses() != null) {
                        for (var respEntry : operation.getResponses().entrySet()) {
                            var statusCode = respEntry.getKey();
                            var response = respEntry.getValue();

                            if (hasInlineSchemaInResponse(response, componentSchemas)) {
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
                            if (hasInlineSchemaInParameter(param, componentSchemas)) {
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

        private boolean hasInlineSchemaInRequestBody(
                Operation operation, Map<Schema<?>, Boolean> componentSchemas) {
            var requestBody = operation.getRequestBody();
            if (requestBody == null || requestBody.getContent() == null) {
                return false;
            }

            for (var mediaType : requestBody.getContent().values()) {
                if (isInlineSchema(mediaType.getSchema(), componentSchemas)) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasInlineSchemaInResponse(
                ApiResponse response, Map<Schema<?>, Boolean> componentSchemas) {
            if (response.getContent() == null) {
                return false;
            }

            for (var mediaType : response.getContent().values()) {
                if (isInlineSchema(mediaType.getSchema(), componentSchemas)) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasInlineSchemaInParameter(
                Parameter param, Map<Schema<?>, Boolean> componentSchemas) {
            return param.getSchema() != null && isInlineSchema(param.getSchema(), componentSchemas);
        }

        private boolean isInlineSchema(Schema<?> schema, Map<Schema<?>, Boolean> componentSchemas) {
            if (schema == null) {
                return false;
            }

            if (schema.get$ref() != null || componentSchemas.containsKey(schema)) {
                return false;
            }

            if (Schemas.hasType(schema, "array")) {
                return isInlineSchema(schema.getItems(), componentSchemas);
            }

            return Schemas.hasType(schema, "object") || schema.getProperties() != null;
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

    /** Rule: Schema property names SHOULD use camelCase (Inditex camel-case-for-properties). */
    public static final class SchemaPropertiesUseCamelCaseRule implements ValidationRule {

        private static final Pattern CAMEL_CASE_PROP = Pattern.compile("^[a-z][a-zA-Z0-9]*$");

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
                for (var propName : schema.getProperties().keySet()) {
                    if (!CAMEL_CASE_PROP.matcher(propName).matches()
                            && !"_links".equals(propName)) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.schemas."
                                                + schemaName
                                                + ".properties."
                                                + propName,
                                        propName,
                                        "camelCase property name (e.g., firstName, createdAt)",
                                        "Rename property '" + propName + "' to camelCase"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "schemaPropertiesUseCamelCase";
        }

        @Override
        public String description() {
            return "Schema property names SHOULD use camelCase";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /** Rule: Schema names SHOULD NOT end with DTO/Dto suffixes (Inditex dto-schema-name). */
    public static final class SchemasAvoidDtoSuffixRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSchemas() == null) {
                return violations;
            }

            for (var schemaName : spec.getComponents().getSchemas().keySet()) {
                if (schemaName != null && schemaName.toLowerCase().endsWith("dto")) {
                    var suggested = schemaName.substring(0, schemaName.length() - 3);
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "components.schemas." + schemaName,
                                    schemaName,
                                    suggested,
                                    "Remove DTO suffix from schema name: " + suggested));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "schemasAvoidDtoSuffix";
        }

        @Override
        public String description() {
            return "Schema names SHOULD avoid ending with DTO/Dto suffixes";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: String properties and parameters SHOULD define maxLength (Inditex
     * string-properties-required-maxLength / string-parameters-required-maxLength).
     */
    public static final class StringsHaveMaxLengthRule implements ValidationRule {

        private static final Set<String> BOUNDED_STRING_FORMATS =
                Set.of("uuid", "date", "date-time", "byte", "binary");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getComponents() != null && spec.getComponents().getSchemas() != null) {
                for (var schemaEntry : spec.getComponents().getSchemas().entrySet()) {
                    var schemaName = schemaEntry.getKey();
                    var schema = (Schema<?>) schemaEntry.getValue();
                    if (schema == null || schema.getProperties() == null) {
                        continue;
                    }
                    for (var propEntry : schema.getProperties().entrySet()) {
                        var propName = propEntry.getKey();
                        var propSchema = (Schema<?>) propEntry.getValue();
                        if (isUnboundedString(propSchema)) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            "components.schemas."
                                                    + schemaName
                                                    + ".properties."
                                                    + propName,
                                            "String property missing maxLength",
                                            "maxLength defined on string property",
                                            "Add maxLength to string property '"
                                                    + propName
                                                    + "' to mitigate resource exhaustion"));
                        }
                    }
                }
            }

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
                            if (isUnboundedString(param.getSchema())) {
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
                                                "String parameter missing maxLength",
                                                "maxLength defined on string parameter schema",
                                                "Add maxLength to parameter '"
                                                        + param.getName()
                                                        + "' schema"));
                            }
                        }
                    }
                }
            }

            return violations;
        }

        private boolean isUnboundedString(Schema<?> schema) {
            if (schema == null || schema.get$ref() != null || !Schemas.hasType(schema, "string")) {
                return false;
            }
            if (schema.getMaxLength() != null || schema.getPattern() != null) {
                return false;
            }
            if (schema.getEnum() != null && !schema.getEnum().isEmpty()) {
                return false;
            }
            var format = schema.getFormat();
            return format == null || !BOUNDED_STRING_FORMATS.contains(format.toLowerCase());
        }

        @Override
        public String name() {
            return "stringsHaveMaxLength";
        }

        @Override
        public String description() {
            return "String properties and parameters SHOULD define maxLength";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Numeric properties SHOULD define minimum and maximum bounds (Inditex
     * numeric-required-properties-max-min).
     */
    public static final class NumbersHaveMinMaxRule implements ValidationRule {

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
                    if ((Schemas.hasType(propSchema, "integer")
                                    || Schemas.hasType(propSchema, "number"))
                            && (propSchema.getMinimum() == null
                                    || propSchema.getMaximum() == null)) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.schemas."
                                                + schemaName
                                                + ".properties."
                                                + propName,
                                        "Numeric property missing minimum or maximum",
                                        "minimum and maximum defined on numeric property",
                                        "Add minimum and maximum bounds to property '"
                                                + propName
                                                + "'"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "numbersHaveMinMax";
        }

        @Override
        public String description() {
            return "Numeric properties SHOULD define minimum and maximum bounds";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /** Rule: Array schemas SHOULD define maxItems (Inditex array-required-properties). */
    public static final class ArraysHaveMaxItemsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSchemas() == null) {
                return violations;
            }

            for (var schemaEntry : spec.getComponents().getSchemas().entrySet()) {
                var schemaName = schemaEntry.getKey();
                var schema = (Schema<?>) schemaEntry.getValue();
                if (schema == null) {
                    continue;
                }
                if (Schemas.hasType(schema, "array") && schema.getMaxItems() == null) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "components.schemas." + schemaName,
                                    "Array schema missing maxItems",
                                    "maxItems defined on array schema",
                                    "Add maxItems to array schema '" + schemaName + "'"));
                }
                if (schema.getProperties() == null) {
                    continue;
                }
                for (var propEntry : schema.getProperties().entrySet()) {
                    var propName = propEntry.getKey();
                    var propSchema = (Schema<?>) propEntry.getValue();
                    if (Schemas.hasType(propSchema, "array") && propSchema.getMaxItems() == null) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.schemas."
                                                + schemaName
                                                + ".properties."
                                                + propName,
                                        "Array property missing maxItems",
                                        "maxItems defined on array property",
                                        "Add maxItems to array property '" + propName + "'"));
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "arraysHaveMaxItems";
        }

        @Override
        public String description() {
            return "Array schemas SHOULD define maxItems to prevent resource exhaustion";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Schemas and response headers MUST NOT have empty schema definitions (Inditex
     * empty-schema / empty-schema-headers).
     */
    public static final class NoEmptySchemasRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getComponents() != null && spec.getComponents().getSchemas() != null) {
                for (var entry : spec.getComponents().getSchemas().entrySet()) {
                    var schemaName = entry.getKey();
                    var schema = (Schema<?>) entry.getValue();
                    if (isEmptySchema(schema)) {
                        violations.add(
                                new Violation(
                                        name(),
                                        description(),
                                        "components.schemas." + schemaName,
                                        "Empty schema definition",
                                        "Schema with properties, items, composition, or primitive type",
                                        "Define properties or type constraints on schema '"
                                                + schemaName
                                                + "'"));
                    }
                }
            }

            if (spec.getPaths() != null) {
                for (var pathEntry : spec.getPaths().entrySet()) {
                    var path = pathEntry.getKey();
                    for (var opEntry : PathItems.operations(pathEntry.getValue()).entrySet()) {
                        var method = opEntry.getKey();
                        var operation = opEntry.getValue();
                        if (operation.getResponses() == null) {
                            continue;
                        }
                        for (var respEntry : operation.getResponses().entrySet()) {
                            var statusCode = respEntry.getKey();
                            var response = respEntry.getValue();
                            if (response.getHeaders() == null) {
                                continue;
                            }
                            for (var headerEntry : response.getHeaders().entrySet()) {
                                var headerName = headerEntry.getKey();
                                var header = headerEntry.getValue();
                                if (header.getSchema() == null
                                        || isEmptySchema(header.getSchema())) {
                                    violations.add(
                                            new Violation(
                                                    name(),
                                                    description(),
                                                    "paths."
                                                            + path
                                                            + "."
                                                            + method
                                                            + ".responses."
                                                            + statusCode
                                                            + ".headers."
                                                            + headerName,
                                                    "Response header missing schema definition",
                                                    "Header with typed schema",
                                                    "Add schema with type to header '"
                                                            + headerName
                                                            + "'"));
                                }
                            }
                        }
                    }
                }
            }

            return violations;
        }

        private boolean isEmptySchema(Schema<?> schema) {
            if (schema == null) {
                return true;
            }
            if (schema.get$ref() != null) {
                return false;
            }
            var hasComposition =
                    (schema.getAllOf() != null && !schema.getAllOf().isEmpty())
                            || (schema.getOneOf() != null && !schema.getOneOf().isEmpty())
                            || (schema.getAnyOf() != null && !schema.getAnyOf().isEmpty());
            if (hasComposition) {
                return false;
            }
            var primaryType = Schemas.primaryType(schema);
            if (primaryType == null) {
                return schema.getProperties() == null || schema.getProperties().isEmpty();
            }
            if ("object".equals(primaryType)) {
                return (schema.getProperties() == null || schema.getProperties().isEmpty())
                        && schema.getAdditionalProperties() == null;
            }
            if ("array".equals(primaryType)) {
                return schema.getItems() == null;
            }
            return false;
        }

        @Override
        public String name() {
            return "noEmptySchemas";
        }

        @Override
        public String description() {
            return "Schemas and response headers MUST NOT have empty schema definitions";
        }
    }

    /**
     * Rule: All parameters (path, query, header, cookie) MUST define a schema or content (Inditex
     * schema-mandatory-parameters).
     */
    public static final class AllParametersHaveSchemaRule implements ValidationRule {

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
                    var operation = opEntry.getValue();
                    if (operation.getParameters() == null) {
                        continue;
                    }
                    for (var param : operation.getParameters()) {
                        var hasSchema =
                                param.getSchema() != null
                                        && (param.getSchema().get$ref() != null
                                                || Schemas.primaryType(param.getSchema()) != null);
                        var hasContent =
                                param.getContent() != null && !param.getContent().isEmpty();
                        if (!hasSchema && !hasContent) {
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
                                            "Parameter missing schema or content",
                                            "Parameter with typed schema or content",
                                            "Define a schema with type on parameter '"
                                                    + param.getName()
                                                    + "'"));
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "allParametersHaveSchema";
        }

        @Override
        public String description() {
            return "All parameters MUST define a typed schema or content";
        }
    }

    /**
     * Rule: Responses (except 204 and 304) MUST define a response schema (Inditex
     * response-schema-defined).
     */
    public static final class ResponsesHaveSchemaRule implements ValidationRule {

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
                    var operation = opEntry.getValue();
                    if (operation.getResponses() == null) {
                        continue;
                    }
                    for (var respEntry : operation.getResponses().entrySet()) {
                        var statusCode = respEntry.getKey();
                        if ("204".equals(statusCode) || "304".equals(statusCode)) {
                            continue;
                        }
                        var response = respEntry.getValue();
                        if (!hasResponseSchema(response)) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            "paths."
                                                    + path
                                                    + "."
                                                    + method
                                                    + ".responses."
                                                    + statusCode,
                                            "Response " + statusCode + " missing content schema",
                                            "Response content with schema definition",
                                            "Define content and schema for response "
                                                    + statusCode));
                        }
                    }
                }
            }

            return violations;
        }

        private boolean hasResponseSchema(ApiResponse response) {
            if (response == null) {
                return false;
            }
            if (response.get$ref() != null) {
                return true;
            }
            if (response.getContent() == null || response.getContent().isEmpty()) {
                return false;
            }
            return response.getContent().values().stream()
                    .anyMatch(mediaType -> mediaType.getSchema() != null);
        }

        @Override
        public String name() {
            return "responsesHaveSchema";
        }

        @Override
        public String description() {
            return "Responses (except 204 and 304) MUST define a response schema";
        }
    }

    /**
     * Rule: Object schemas SHOULD set additionalProperties: false (Inditex
     * no-additional-properties-defined).
     */
    public static final class ObjectsDefineAdditionalPropertiesRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getComponents() == null || spec.getComponents().getSchemas() == null) {
                return violations;
            }

            for (var entry : spec.getComponents().getSchemas().entrySet()) {
                var schemaName = entry.getKey();
                var schema = (Schema<?>) entry.getValue();
                if (Schemas.hasType(schema, "object")
                        && !Boolean.FALSE.equals(schema.getAdditionalProperties())) {
                    violations.add(
                            new Violation(
                                    name(),
                                    description(),
                                    "components.schemas." + schemaName,
                                    "additionalProperties not set to false",
                                    "additionalProperties: false",
                                    "Set additionalProperties: false on object schema '"
                                            + schemaName
                                            + "'"));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "objectsDefineAdditionalProperties";
        }

        @Override
        public String description() {
            return "Object schemas SHOULD set additionalProperties: false";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
