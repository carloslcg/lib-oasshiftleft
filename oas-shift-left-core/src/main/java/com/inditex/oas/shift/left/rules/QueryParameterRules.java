package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Query parameter naming, typing, and convention validation rules. */
public final class QueryParameterRules {

    private QueryParameterRules() {}

    private static final Pattern CAMEL_CASE = Pattern.compile("^[a-z][a-zA-Z0-9]*$");
    private static final Pattern SNAKE_CASE = Pattern.compile("^[a-z][a-z0-9_]*$");

    /**
     * Rule: Query parameters SHOULD follow consistent naming convention.
     *
     * <p>APIs should use consistent naming convention (camelCase or snake_case) for query
     * parameters throughout the specification.
     */
    public static final class QueryParametersFollowNamingConventionRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            // Collect all query parameter names
            var camelCaseParams = new HashSet<String>();
            var snakeCaseParams = new HashSet<String>();
            var otherParams = new HashSet<String>();

            spec.getPaths()
                    .forEach((path, pathItem) ->
                            PathItems.operations(pathItem)
                                    .values()
                                    .forEach(op ->
                                            categorizeParameters(
                                                    op,
                                                    camelCaseParams,
                                                    snakeCaseParams,
                                                    otherParams)));

            // Check for mixed conventions
            var hasCamelCase = !camelCaseParams.isEmpty();
            var hasSnakeCase = !snakeCaseParams.isEmpty();

            if (hasCamelCase && hasSnakeCase) {
                violations.add(
                        new Violation(
                                "queryParametersFollowNamingConvention",
                                "Query parameters SHOULD follow consistent naming convention",
                                "paths",
                                null,
                                "Mixed camelCase and snake_case: "
                                        + camelCaseParams
                                        + " and "
                                        + snakeCaseParams,
                                "Use consistent convention throughout API",
                                "Choose either camelCase or snake_case and use it consistently for"
                                        + " all query parameters"));
            }

            // Report parameters that don't follow either convention
            if (!otherParams.isEmpty()) {
                violations.add(
                        new Violation(
                                "queryParametersFollowNamingConvention",
                                "Query parameters SHOULD use camelCase or snake_case",
                                "paths",
                                null,
                                "Non-standard naming: " + otherParams,
                                "Use camelCase or snake_case",
                                "Rename parameters to follow camelCase or snake_case convention"));
            }

            return violations;
        }

        private void categorizeParameters(
                Operation operation,
                Set<String> camelCase,
                Set<String> snakeCase,
                Set<String> other) {
            if (operation.getParameters() == null) {
                return;
            }

            operation.getParameters().stream()
                    .filter(p -> "query".equals(p.getIn()) && p.getName() != null)
                    .forEach(p -> {
                        var name = p.getName();
                        if (CAMEL_CASE.matcher(name).matches()) {
                            camelCase.add(name);
                        } else if (SNAKE_CASE.matcher(name).matches()) {
                            snakeCase.add(name);
                        } else {
                            other.add(name);
                        }
                    });
        }

        @Override
        public String name() {
            return "queryParametersFollowNamingConvention";
        }
    }

    /**
     * Rule: Query parameters MUST have schema with type definition.
     *
     * <p>All query parameters must include a schema that defines the parameter type for proper
     * client code generation and validation.
     */
    public static final class QueryParametersHaveSchemaRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) ->
                            PathItems.operations(pathItem)
                                    .forEach((method, operation) ->
                                            checkOperation(path, method, operation, violations)));

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getParameters() == null) {
                return;
            }

            operation.getParameters().stream()
                    .filter(p -> "query".equals(p.getIn()))
                    .forEach(p -> {
                        if (p.getSchema() == null) {
                            violations.add(
                                    new Violation(
                                            "queryParametersHaveSchema",
                                            "Query parameters MUST have schema with type",
                                            "paths."
                                                    + path
                                                    + "."
                                                    + method
                                                    + ".parameters."
                                                    + p.getName(),
                                            null,
                                            "No schema defined",
                                            "Add schema with type",
                                            "Define schema with type (string, integer,"
                                                    + " boolean, array)"));
                        } else if (Schemas.primaryType(p.getSchema()) == null) {
                            violations.add(
                                    new Violation(
                                            "queryParametersHaveSchema",
                                            "Query parameter schema MUST define type",
                                            "paths."
                                                    + path
                                                    + "."
                                                    + method
                                                    + ".parameters."
                                                    + p.getName(),
                                            null,
                                            "Schema without type",
                                            "Add type to schema",
                                            "Specify type in schema (string, integer,"
                                                    + " boolean, array)"));
                        }
                    });
        }

        @Override
        public String name() {
            return "queryParametersHaveSchema";
        }
    }

    /**
     * Rule: Common filtering parameters SHOULD use appropriate types.
     *
     * <p>Common filtering patterns should use appropriate schema types for better validation and
     * client generation.
     */
    public static final class FilteringParametersAreTypedRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) ->
                            PathItems.operations(pathItem)
                                    .forEach((method, operation) ->
                                            checkOperation(path, method, operation, violations)));

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getParameters() == null) {
                return;
            }

            operation.getParameters().stream()
                    .filter(p -> "query".equals(p.getIn()) && p.getSchema() != null)
                    .forEach(p -> checkFilterParameter(path, method, p, violations));
        }

        private void checkFilterParameter(
                String path, String method, Parameter param, List<Violation> violations) {
            var name = param.getName();
            if (name == null) {
                return;
            }

            var nameLower = name.toLowerCase();

            // Check date/time parameters
            if (nameLower.contains("date")
                    || nameLower.contains("time")
                    || nameLower.endsWith("at")
                    || nameLower.endsWith("before")
                    || nameLower.endsWith("after")) {
                if (!Schemas.hasType(param.getSchema(), "string")
                        || !"date-time".equals(param.getSchema().getFormat())) {
                    violations.add(
                            new Violation(
                                    "filteringParametersAreTyped",
                                    "Date/time filter parameters SHOULD use string with date-time"
                                            + " format",
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".parameters."
                                            + param.getName(),
                                    null,
                                    "Type: " + Schemas.primaryType(param.getSchema()),
                                    "Type: string, format: date-time",
                                    "Use type: string with format: date-time for date/time"
                                            + " parameters"));
                }
            }

            // Check boolean parameters
            if (nameLower.startsWith("is")
                    || nameLower.startsWith("has")
                    || nameLower.startsWith("enable")) {
                if (!Schemas.hasType(param.getSchema(), "boolean")) {
                    violations.add(
                            new Violation(
                                    "filteringParametersAreTyped",
                                    "Boolean filter parameters SHOULD use boolean type",
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".parameters."
                                            + param.getName(),
                                    null,
                                    "Type: " + Schemas.primaryType(param.getSchema()),
                                    "Type: boolean",
                                    "Use type: boolean for is*/has*/enable* parameters"));
                }
            }
        }

        @Override
        public String name() {
            return "filteringParametersAreTyped";
        }
    }

    /**
     * Rule: Reserved parameter names SHOULD follow standard conventions.
     *
     * <p>Common reserved parameter names (limit, offset, sort, etc.) should follow industry
     * standard patterns for consistency.
     */
    public static final class ReservedParameterNamesFollowConventionRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            spec.getPaths()
                    .forEach((path, pathItem) ->
                            PathItems.operations(pathItem)
                                    .forEach((method, operation) ->
                                            checkOperation(path, method, operation, violations)));

            return violations;
        }

        private void checkOperation(
                String path, String method, Operation operation, List<Violation> violations) {
            if (operation.getParameters() == null) {
                return;
            }

            operation.getParameters().stream()
                    .filter(p -> "query".equals(p.getIn()) && p.getSchema() != null)
                    .forEach(p -> checkReservedParameter(path, method, p, violations));
        }

        private void checkReservedParameter(
                String path, String method, Parameter param, List<Violation> violations) {
            var name = param.getName();
            if (name == null) {
                return;
            }

            var nameLower = name.toLowerCase();

            // Check limit/pageSize parameters
            if (nameLower.equals("limit") || nameLower.equals("pagesize")) {
                if (!Schemas.hasType(param.getSchema(), "integer")) {
                    violations.add(
                            new Violation(
                                    "reservedParameterNamesFollowConvention",
                                    "Pagination 'limit' parameter SHOULD be integer type",
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".parameters."
                                            + param.getName(),
                                    null,
                                    "Type: " + Schemas.primaryType(param.getSchema()),
                                    "Type: integer",
                                    "Use type: integer for limit/pageSize parameters"));
                }
            }

            // Check offset/page parameters
            if (nameLower.equals("offset") || nameLower.equals("page")) {
                if (!Schemas.hasType(param.getSchema(), "integer")) {
                    violations.add(
                            new Violation(
                                    "reservedParameterNamesFollowConvention",
                                    "Pagination 'offset'/'page' parameter SHOULD be integer type",
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".parameters."
                                            + param.getName(),
                                    null,
                                    "Type: " + Schemas.primaryType(param.getSchema()),
                                    "Type: integer",
                                    "Use type: integer for offset/page parameters"));
                }
            }

            // Check sort/sortBy parameters
            if (nameLower.equals("sort") || nameLower.equals("sortby")) {
                if (!Schemas.hasType(param.getSchema(), "string")) {
                    violations.add(
                            new Violation(
                                    "reservedParameterNamesFollowConvention",
                                    "Sort parameters SHOULD be string type",
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".parameters."
                                            + param.getName(),
                                    null,
                                    "Type: " + Schemas.primaryType(param.getSchema()),
                                    "Type: string",
                                    "Use type: string for sort/sortBy parameters"));
                }
            }
        }

        @Override
        public String name() {
            return "reservedParameterNamesFollowConvention";
        }
    }

    /** Rule: Query parameters MUST use strict camelCase (Inditex query-camel-case). */
    public static final class QueryParametersUseCamelCaseRule implements ValidationRule {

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
                        if ("query".equals(param.getIn())
                                && param.getName() != null
                                && !CAMEL_CASE.matcher(param.getName()).matches()) {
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
                                            param.getName(),
                                            "camelCase query parameter (e.g., pageSize, createdAfter)",
                                            "Rename query parameter '"
                                                    + param.getName()
                                                    + "' to camelCase"));
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "queryParametersUseCamelCase";
        }

        @Override
        public String description() {
            return "Query parameters SHOULD use camelCase naming";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }

    /**
     * Rule: Query parameters SHOULD NOT be {@code required: true}, and optional scalar query
     * parameters SHOULD declare a {@code default} value (Inditex query parameter convention).
     */
    public static final class QueryParametersAreOptionalWithDefaultsRule implements ValidationRule {

        private static final Set<String> SCALAR_TYPES =
                Set.of("string", "integer", "number", "boolean");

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
                        if (!"query".equals(param.getIn()) || param.getName() == null) {
                            continue;
                        }
                        var location =
                                "paths." + path + "." + method + ".parameters." + param.getName();
                        if (Boolean.TRUE.equals(param.getRequired())) {
                            violations.add(
                                    new Violation(
                                            name(),
                                            description(),
                                            location,
                                            "required: true",
                                            "required: false with default value",
                                            "Make query parameter '"
                                                    + param.getName()
                                                    + "' optional (required: false) and provide a default"));
                        } else if (param.getSchema() != null) {
                            var type = Schemas.primaryType(param.getSchema());
                            if (type != null
                                    && SCALAR_TYPES.contains(type)
                                    && param.getSchema().getDefault() == null) {
                                violations.add(
                                        new Violation(
                                                name(),
                                                description(),
                                                location,
                                                "Optional query parameter missing default value",
                                                "Schema with default value",
                                                "Add default value to query parameter '"
                                                        + param.getName()
                                                        + "' schema"));
                            }
                        }
                    }
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "queryParametersAreOptionalWithDefaults";
        }

        @Override
        public String description() {
            return "Query parameters SHOULD be optional and define a default value";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
