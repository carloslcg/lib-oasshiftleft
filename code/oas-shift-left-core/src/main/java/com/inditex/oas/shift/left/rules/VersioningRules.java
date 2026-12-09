package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** Validation rules for API versioning standards and compatibility. */
public final class VersioningRules {

    private VersioningRules() {}

    /** Rule: All paths MUST include an API version (e.g., /v1/, /v2/). */
    public static final class PathsMustIncludeVersionRule implements ValidationRule {

        private static final Pattern VERSION_PATTERN = Pattern.compile("^/v\\d+/");
        private static final Pattern SERVER_VERSION_PATTERN = Pattern.compile("/v\\d+(/|$)");

        private final boolean allowServerVersion;

        public PathsMustIncludeVersionRule() {
            this(false);
        }

        public PathsMustIncludeVersionRule(boolean allowServerVersion) {
            this.allowServerVersion = allowServerVersion;
        }

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            if ((allowServerVersion || hasInditexGeneratorExtension(spec))
                    && hasVersionInServers(spec)) {
                return violations;
            }

            for (var path : spec.getPaths().keySet()) {
                if (!hasVersionInPath(path)) {
                    violations.add(createViolation(path));
                }
            }

            return violations;
        }

        private boolean hasInditexGeneratorExtension(OpenAPI spec) {
            return spec.getExtensions() != null
                    && spec.getExtensions().containsKey("x-itx-generator");
        }

        private boolean hasVersionInServers(OpenAPI spec) {
            if (spec.getServers() == null || spec.getServers().isEmpty()) {
                return false;
            }
            return spec.getServers().stream()
                    .map(s -> s.getUrl())
                    .filter(Objects::nonNull)
                    .anyMatch(url -> SERVER_VERSION_PATTERN.matcher(url).find());
        }

        private boolean hasVersionInPath(String path) {
            return VERSION_PATTERN.matcher(path).find();
        }

        private Violation createViolation(String path) {
            var suggestedPath = path.startsWith("/") ? "/v1" + path : "/v1/" + path;

            return new Violation(
                    name(),
                    "API paths MUST include version in URI (e.g., /v1/, /v2/)",
                    "paths." + path,
                    path,
                    suggestedPath,
                    "Add version prefix to path: " + suggestedPath);
        }

        @Override
        public String name() {
            return "pathsMustIncludeVersion";
        }

        @Override
        public String description() {
            return "Validates that all API paths include a version number in the URI";
        }
    }

    /** Rule: Detect breaking changes between two versions of an OpenAPI specification. */
    public static final class BreakingChangeRule implements CompatibilityRule {

        @Override
        public List<Violation> validate(OpenAPI oldSpec, OpenAPI newSpec) {
            var violations = new ArrayList<Violation>();

            if (oldSpec.getPaths() != null) {
                if (newSpec.getPaths() == null) {
                    violations.add(createBreakingViolation("paths", "All paths removed"));
                } else {
                    for (var path : oldSpec.getPaths().keySet()) {
                        if (!newSpec.getPaths().containsKey(path)) {
                            violations.add(
                                    createBreakingViolation("paths." + path, "Path removed"));
                        } else {
                            var oldPath = oldSpec.getPaths().get(path);
                            var newPath = newSpec.getPaths().get(path);
                            checkOperationCompatibility(path, oldPath, newPath, violations);
                        }
                    }
                }
            }

            checkSchemaCompatibility(oldSpec, newSpec, violations);

            return violations;
        }

        private void checkOperationCompatibility(
                String path, PathItem oldPath, PathItem newPath, List<Violation> violations) {
            var oldOps = PathItems.operations(oldPath);
            var newOps = PathItems.operations(newPath);
            for (var entry : oldOps.entrySet()) {
                var method = entry.getKey();
                var oldOp = entry.getValue();
                var newOp = newOps.get(method);
                if (newOp == null) {
                    violations.add(
                            createBreakingViolation(
                                    "paths." + path + "." + method,
                                    method.toUpperCase() + " operation removed"));
                } else {
                    checkParameterCompatibility(path, method, oldOp, newOp, violations);
                    checkRequestBodyCompatibility(path, method, oldOp, newOp, violations);
                }
            }
        }

        private void checkParameterCompatibility(
                String path,
                String method,
                Operation oldOp,
                Operation newOp,
                List<Violation> violations) {
            if (newOp.getParameters() == null) {
                return;
            }
            var oldParamsByName = new HashMap<String, Parameter>();
            if (oldOp.getParameters() != null) {
                for (var p : oldOp.getParameters()) {
                    if (p.getName() != null) {
                        oldParamsByName.put(p.getName(), p);
                    }
                }
            }
            for (var newParam : newOp.getParameters()) {
                var paramName = newParam.getName();
                if (paramName == null) {
                    continue;
                }
                var location = "paths." + path + "." + method + ".parameters." + paramName;
                var oldParam = oldParamsByName.get(paramName);
                if (oldParam == null) {
                    if (Boolean.TRUE.equals(newParam.getRequired())) {
                        violations.add(
                                createBreakingViolation(
                                        location,
                                        "New required parameter '" + paramName + "' added"));
                    }
                    continue;
                }
                if (!Boolean.TRUE.equals(oldParam.getRequired())
                        && Boolean.TRUE.equals(newParam.getRequired())) {
                    violations.add(
                            createBreakingViolation(
                                    location,
                                    "Optional parameter '" + paramName + "' became required"));
                }
                var oldType = Schemas.primaryType(oldParam.getSchema());
                var newType = Schemas.primaryType(newParam.getSchema());
                if (oldType != null && newType != null && !Objects.equals(oldType, newType)) {
                    violations.add(
                            createBreakingViolation(
                                    location,
                                    "Parameter type changed from " + oldType + " to " + newType));
                }
            }
        }

        private void checkRequestBodyCompatibility(
                String path,
                String method,
                Operation oldOp,
                Operation newOp,
                List<Violation> violations) {
            var oldSchema = extractRequestSchema(oldOp);
            var newSchema = extractRequestSchema(newOp);
            if (oldSchema == null || newSchema == null || newSchema.getRequired() == null) {
                return;
            }
            Set<String> oldRequired =
                    oldSchema.getRequired() != null
                            ? new HashSet<>(oldSchema.getRequired())
                            : Set.of();
            for (var reqField : newSchema.getRequired()) {
                if (!oldRequired.contains(reqField)) {
                    violations.add(
                            createBreakingViolation(
                                    "paths."
                                            + path
                                            + "."
                                            + method
                                            + ".requestBody.properties."
                                            + reqField,
                                    "New required request property '" + reqField + "' added"));
                }
            }
        }

        private Schema<?> extractRequestSchema(Operation operation) {
            if (operation.getRequestBody() == null
                    || operation.getRequestBody().getContent() == null) {
                return null;
            }
            for (var mediaType : operation.getRequestBody().getContent().values()) {
                if (mediaType != null && mediaType.getSchema() != null) {
                    return mediaType.getSchema();
                }
            }
            return null;
        }

        private void checkSchemaCompatibility(
                OpenAPI oldSpec, OpenAPI newSpec, List<Violation> violations) {
            if (oldSpec.getComponents() == null || oldSpec.getComponents().getSchemas() == null)
                return;
            if (newSpec.getComponents() == null || newSpec.getComponents().getSchemas() == null) {
                violations.add(
                        createBreakingViolation("components.schemas", "All schemas removed"));
                return;
            }

            var oldSchemas = oldSpec.getComponents().getSchemas();
            var newSchemas = newSpec.getComponents().getSchemas();

            for (var entry : oldSchemas.entrySet()) {
                var schemaName = entry.getKey();
                var oldSchema = entry.getValue();

                if (!newSchemas.containsKey(schemaName)) {
                    violations.add(
                            createBreakingViolation(
                                    "components.schemas." + schemaName, "Schema removed"));
                } else {
                    var newSchema = newSchemas.get(schemaName);
                    checkFieldCompatibility(schemaName, oldSchema, newSchema, violations);
                }
            }
        }

        private void checkFieldCompatibility(
                String schemaName,
                Schema<?> oldSchema,
                Schema<?> newSchema,
                List<Violation> violations) {
            if (oldSchema.getProperties() == null) return;
            if (newSchema.getProperties() == null) {
                violations.add(
                        createBreakingViolation(
                                "components.schemas." + schemaName + ".properties",
                                "All properties removed"));
                return;
            }

            for (var entry : oldSchema.getProperties().entrySet()) {
                var fieldName = entry.getKey();
                var oldFieldSchema = (Schema<?>) entry.getValue();
                var location = "components.schemas." + schemaName + ".properties." + fieldName;
                if (!newSchema.getProperties().containsKey(fieldName)) {
                    violations.add(createBreakingViolation(location, "Field removed"));
                } else {
                    var newFieldSchema = (Schema<?>) newSchema.getProperties().get(fieldName);
                    var oldType = Schemas.primaryType(oldFieldSchema);
                    var newType = Schemas.primaryType(newFieldSchema);
                    if (oldType != null && newType != null && !Objects.equals(oldType, newType)) {
                        violations.add(
                                createBreakingViolation(
                                        location,
                                        "Field type changed from " + oldType + " to " + newType));
                    }
                }
            }
        }

        private Violation createBreakingViolation(String location, String message) {
            return new Violation(
                    name(),
                    description(),
                    location,
                    message,
                    "Keep existing contract compatible or bump major version",
                    "Do not remove elements, change types, or add required inputs in a non-breaking update");
        }

        @Override
        public String name() {
            return "detectBreakingChanges";
        }
    }

    /**
     * Rule: info.version MUST follow Semantic Versioning X.Y.Z (Inditex
     * must-use-semantic-versioning).
     */
    public static final class InfoVersionUsesSemVerRule implements ValidationRule {

        private static final Pattern CORE_SEMVER_PATTERN =
                Pattern.compile("^(?:0|[1-9]\\d*)\\.(?:0|[1-9]\\d*)\\.(?:0|[1-9]\\d*)$");
        private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[0-9A-Za-z.-]+$");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            var version = spec.getInfo() != null ? spec.getInfo().getVersion() : null;
            if (!isValidSemVer(version)) {
                violations.add(
                        new Violation(
                                name(),
                                description(),
                                "info.version",
                                String.valueOf(version),
                                "Semantic Version X.Y.Z (e.g., 1.0.0)",
                                "Set info.version to a valid SemVer string (e.g., 1.0.0)"));
            }
            return violations;
        }

        private boolean isValidSemVer(String raw) {
            if (raw == null) {
                return false;
            }
            var trimmed = raw.trim();
            var plusIdx = trimmed.indexOf('+');
            var withoutBuild = plusIdx >= 0 ? trimmed.substring(0, plusIdx) : trimmed;
            if (plusIdx >= 0
                    && !IDENTIFIER_PATTERN.matcher(trimmed.substring(plusIdx + 1)).matches()) {
                return false;
            }
            var dashIdx = withoutBuild.indexOf('-');
            var core = dashIdx >= 0 ? withoutBuild.substring(0, dashIdx) : withoutBuild;
            if (dashIdx >= 0
                    && !IDENTIFIER_PATTERN.matcher(withoutBuild.substring(dashIdx + 1)).matches()) {
                return false;
            }
            return CORE_SEMVER_PATTERN.matcher(core).matches();
        }

        @Override
        public String name() {
            return "infoVersionUsesSemVer";
        }

        @Override
        public String description() {
            return "API info.version MUST follow Semantic Versioning (X.Y.Z)";
        }
    }
}
