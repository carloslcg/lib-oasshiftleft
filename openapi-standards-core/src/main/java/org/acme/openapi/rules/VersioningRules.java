package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Schema;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.acme.openapi.violations.Violation;

/** Validation rules for API versioning standards and compatibility. */
public final class VersioningRules {

    private VersioningRules() {}

    /** Rule: All paths MUST include an API version (e.g., /v1/, /v2/). */
    public static final class PathsMustIncludeVersionRule implements ValidationRule {

        private static final Pattern VERSION_PATTERN = Pattern.compile("^/v\\d+/");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var path : spec.getPaths().keySet()) {
                if (!hasVersionInPath(path)) {
                    violations.add(createViolation(path));
                }
            }

            return violations;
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
                    violations.add(createRemovalViolation("paths", "All paths removed"));
                } else {
                    // Check for removed paths
                    for (var path : oldSpec.getPaths().keySet()) {
                        if (!newSpec.getPaths().containsKey(path)) {
                            violations.add(createRemovalViolation("paths." + path, "Path removed"));
                        } else {
                            // Check for removed operations in existing path
                            var oldPath = oldSpec.getPaths().get(path);
                            var newPath = newSpec.getPaths().get(path);
                            checkOperationRemoval(path, oldPath, newPath, violations);
                        }
                    }
                }
            }

            // Check for breaking changes in schemas
            checkSchemaCompatibility(oldSpec, newSpec, violations);

            return violations;
        }

        private void checkOperationRemoval(
                String path, PathItem oldPath, PathItem newPath, List<Violation> violations) {
            if (oldPath.getGet() != null && newPath.getGet() == null)
                violations.add(
                        createRemovalViolation("paths." + path + ".get", "GET operation removed"));
            if (oldPath.getPost() != null && newPath.getPost() == null)
                violations.add(
                        createRemovalViolation(
                                "paths." + path + ".post", "POST operation removed"));
            if (oldPath.getPut() != null && newPath.getPut() == null)
                violations.add(
                        createRemovalViolation("paths." + path + ".put", "PUT operation removed"));
            if (oldPath.getDelete() != null && newPath.getDelete() == null)
                violations.add(
                        createRemovalViolation(
                                "paths." + path + ".delete", "DELETE operation removed"));
            if (oldPath.getPatch() != null && newPath.getPatch() == null)
                violations.add(
                        createRemovalViolation(
                                "paths." + path + ".patch", "PATCH operation removed"));
        }

        private void checkSchemaCompatibility(
                OpenAPI oldSpec, OpenAPI newSpec, List<Violation> violations) {
            if (oldSpec.getComponents() == null || oldSpec.getComponents().getSchemas() == null)
                return;
            if (newSpec.getComponents() == null || newSpec.getComponents().getSchemas() == null) {
                violations.add(createRemovalViolation("components.schemas", "All schemas removed"));
                return;
            }

            var oldSchemas = oldSpec.getComponents().getSchemas();
            var newSchemas = newSpec.getComponents().getSchemas();

            for (var entry : oldSchemas.entrySet()) {
                var schemaName = entry.getKey();
                var oldSchema = entry.getValue();

                if (!newSchemas.containsKey(schemaName)) {
                    violations.add(
                            createRemovalViolation(
                                    "components.schemas." + schemaName, "Schema removed"));
                } else {
                    var newSchema = newSchemas.get(schemaName);
                    checkFieldRemoval(schemaName, oldSchema, newSchema, violations);
                }
            }
        }

        private void checkFieldRemoval(
                String schemaName,
                Schema<?> oldSchema,
                Schema<?> newSchema,
                List<Violation> violations) {
            if (oldSchema.getProperties() == null) return;
            if (newSchema.getProperties() == null) {
                violations.add(
                        createRemovalViolation(
                                "components.schemas." + schemaName + ".properties",
                                "All properties removed"));
                return;
            }

            for (var fieldName : oldSchema.getProperties().keySet()) {
                if (!newSchema.getProperties().containsKey(fieldName)) {
                    violations.add(
                            createRemovalViolation(
                                    "components.schemas." + schemaName + ".properties." + fieldName,
                                    "Field removed"));
                }
            }
        }

        private Violation createRemovalViolation(String location, String message) {
            return new Violation(
                    name(),
                    "Breaking changes MUST be avoided within the same major version",
                    location,
                    message,
                    "Keep existing element or bump major version",
                    "Do not remove endpoints, operations, or fields in a non-breaking update");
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

        private static final Pattern SEMVER_PATTERN =
                Pattern.compile(
                        "^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(?:-((?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?$");

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();
            var version = spec.getInfo() != null ? spec.getInfo().getVersion() : null;
            if (version == null || !SEMVER_PATTERN.matcher(version.trim()).matches()) {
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
