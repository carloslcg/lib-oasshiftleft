package com.inditex.oas.shift.left.rules;

import com.inditex.oas.shift.left.violations.Violation;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Validation rules for resource nesting depth standards. */
public final class ResourceNestingRules {

    private ResourceNestingRules() {
        // Utility class
    }

    /**
     * Rule: Resources SHOULD NOT be nested more than N levels deep.
     *
     * <p>Rationale: Deep nesting creates tight coupling and complex authorization logic. Use query
     * parameters or separate endpoints for deeply nested relationships.
     */
    public static final class MaximumDepthRule implements ValidationRule {

        private static final Pattern VERSION_PATTERN = Pattern.compile("^/v\\d+");
        private static final Pattern PATH_PARAM_PATTERN = Pattern.compile("\\{[^}]+}");

        private final int maxDepth;

        public MaximumDepthRule(int maxDepth) {
            this.maxDepth = maxDepth;
        }

        @Override
        public List<Violation> validate(OpenAPI spec) {
            var violations = new ArrayList<Violation>();

            if (spec.getPaths() == null) {
                return violations;
            }

            for (var pathEntry : spec.getPaths().entrySet()) {
                var path = pathEntry.getKey();
                var depth = calculateResourceDepth(path);

                if (depth > maxDepth) {
                    violations.add(createViolation(path, depth));
                }
            }

            return violations;
        }

        private int calculateResourceDepth(String path) {
            // Remove leading slash
            if (path.startsWith("/")) {
                path = path.substring(1);
            }

            // Remove version prefix if present (e.g., "v1/", "v2/")
            path = VERSION_PATTERN.matcher(path).replaceFirst("");
            if (path.startsWith("/")) {
                path = path.substring(1);
            }

            // Split by slash
            var segments = path.split("/");

            // Count only resource segments (not path parameters)
            var resourceCount = 0;
            for (var segment : segments) {
                if (!segment.isEmpty() && !PATH_PARAM_PATTERN.matcher(segment).matches()) {
                    resourceCount++;
                }
            }

            return resourceCount;
        }

        private Violation createViolation(String path, int actualDepth) {
            return new Violation(
                    name(),
                    "Resources SHOULD NOT be nested more than " + maxDepth + " levels deep",
                    "paths." + path,
                    "Nesting depth of " + actualDepth + " exceeds maximum of " + maxDepth,
                    "Maximum " + maxDepth + " levels of nesting",
                    "Refactor to use query parameters or separate endpoints for deep relationships");
        }

        @Override
        public String name() {
            return "maximumDepth";
        }

        @Override
        public String description() {
            return "Validates that resource nesting does not exceed maximum depth of " + maxDepth;
        }

        @Override
        public RequirementLevel level() {
            return RequirementLevel.SHOULD;
        }
    }
}
