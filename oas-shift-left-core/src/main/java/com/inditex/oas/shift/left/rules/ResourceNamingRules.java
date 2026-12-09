package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

/** Resource naming validation rules. */
public final class ResourceNamingRules {

    private static final Pattern NON_KEBAB_CASE_PATTERN = Pattern.compile(".*[A-Z_].*");

    private ResourceNamingRules() {}

    /** Validates that collection resources use plural nouns. */
    public static final class CollectionPluralNounsRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var entry : spec.getPaths().entrySet()) {
                var path = entry.getKey();
                var pathItem = entry.getValue();

                if (isCollectionEndpoint(pathItem) && appearsSingular(path)) {
                    violations.add(createViolation(path));
                }
            }

            return violations;
        }

        @Override
        public String name() {
            return "collectionsMustUsePluralNouns";
        }

        @Override
        public String description() {
            return "Collection resources MUST use plural nouns (e.g., /users not /user)";
        }

        private boolean isCollectionEndpoint(PathItem pathItem) {
            if (pathItem == null
                    || pathItem.getGet() == null
                    || pathItem.getGet().getResponses() == null) {
                return false;
            }

            return pathItem.getGet().getResponses().values().stream()
                    .anyMatch(this::isArrayResponse);
        }

        private boolean isArrayResponse(ApiResponse response) {
            if (response.getContent() == null) {
                return false;
            }

            return response.getContent().values().stream()
                    .anyMatch(mediaType -> {
                        return Schemas.hasType(mediaType.getSchema(), "array");
                    });
        }

        private boolean appearsSingular(String path) {
            var lastSegment = extractLastStaticSegment(path);

            if (lastSegment == null) {
                return false;
            }

            return !isPlural(lastSegment);
        }

        private String extractLastStaticSegment(String path) {
            var segments = path.split("/");
            for (var i = segments.length - 1; i >= 0; i--) {
                var segment = segments[i];
                if (!segment.contains("{") && !segment.isEmpty()) {
                    return segment;
                }
            }
            return null;
        }

        private boolean isPlural(String segment) {
            return segment.endsWith("s");
        }

        private Violation createViolation(String path) {
            var suggestedPath = path + "s";

            return new Violation(
                    name(),
                    description(),
                    "paths." + path,
                    path,
                    suggestedPath,
                    "Rename path to use plural noun: " + suggestedPath);
        }
    }

    /** Validates that path segments use kebab-case. */
    public static final class KebabCasePathRule implements ValidationRule {

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var path : spec.getPaths().keySet()) {
                violations.addAll(validatePathSegments(path));
            }

            return violations;
        }

        @Override
        public String name() {
            return "pathSegmentsMustUseKebabCase";
        }

        @Override
        public String description() {
            return "Path segments MUST use kebab-case for multi-word names";
        }

        private List<Violation> validatePathSegments(String path) {
            var violations = new ArrayList<Violation>();
            var segments = path.split("/");

            for (var segment : segments) {
                if (isIgnoredSegment(segment)) {
                    continue;
                }

                if (!isKebabCase(segment)) {
                    violations.add(createViolation(path, segment));
                }
            }

            return violations;
        }

        private boolean isIgnoredSegment(String segment) {
            return segment.isEmpty() || segment.contains("{");
        }

        private boolean isKebabCase(String segment) {
            return !NON_KEBAB_CASE_PATTERN.matcher(segment).matches();
        }

        private Violation createViolation(String path, String segment) {
            var suggested = toKebabCase(segment);

            return new Violation(
                    name(),
                    description(),
                    "paths." + path,
                    segment,
                    suggested,
                    "Convert path segment to kebab-case: " + suggested);
        }

        private String toKebabCase(String segment) {
            var fromCamelCase = segment.replaceAll("([a-z])([A-Z])", "$1-$2");
            var fromSnakeCase = fromCamelCase.replace("_", "-");
            return fromSnakeCase.toLowerCase();
        }
    }

    /** Validates that path parameters use camelCase (Inditex path-parameters-camel-case). */
    public static final class PathParametersUseCamelCaseRule implements ValidationRule {

        private static final Pattern CAMEL_CASE_PATTERN = Pattern.compile("^[a-z][a-zA-Z0-9]*$");
        private static final Pattern PATH_PARAM_TOKEN = Pattern.compile("\\{([^}]+)}");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var pathItem = pathEntry.getValue();
                var reportedNames = new HashSet<String>();

                var matcher = PATH_PARAM_TOKEN.matcher(path);
                while (matcher.find()) {
                    var paramName = matcher.group(1);
                    if (!CAMEL_CASE_PATTERN.matcher(paramName).matches()
                            && reportedNames.add(paramName)) {
                        violations.add(createViolation("paths." + path, paramName));
                    }
                }

                for (var opEntry : PathItems.operations(pathItem).entrySet()) {
                    var method = opEntry.getKey();
                    var operation = opEntry.getValue();
                    if (operation.getParameters() == null) {
                        continue;
                    }
                    for (var param : operation.getParameters()) {
                        if ("path".equals(param.getIn())
                                && param.getName() != null
                                && !CAMEL_CASE_PATTERN.matcher(param.getName()).matches()
                                && reportedNames.add(param.getName())) {
                            violations.add(
                                    createViolation(
                                            "paths."
                                                    + path
                                                    + "."
                                                    + method
                                                    + ".parameters."
                                                    + param.getName(),
                                            param.getName()));
                        }
                    }
                }
            }

            return violations;
        }

        private Violation createViolation(String location, String paramName) {
            return new Violation(
                    name(),
                    description(),
                    location,
                    paramName,
                    "camelCase path parameter (e.g., userId, orderId)",
                    "Rename path parameter '" + paramName + "' to camelCase");
        }

        @Override
        public String name() {
            return "pathParametersUseCamelCase";
        }

        @Override
        public String description() {
            return "Path parameters SHOULD use camelCase naming";
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
