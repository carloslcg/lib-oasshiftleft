package org.acme.openapi.standards;

import io.swagger.v3.oas.models.OpenAPI;
import java.util.*;
import java.util.regex.Pattern;
import org.acme.openapi.rules.ValidationRule;

/** Context for validation execution. Holds spec, rules, exceptions, and configuration. */
public final class ValidationContext {

    private final OpenAPI spec;
    private final List<ValidationRule> rules = new ArrayList<>();
    private final Map<ValidationRule, Set<Pattern>> exceptions = new HashMap<>();
    private final Map<ValidationRule, String> justifications = new HashMap<>();

    public ValidationContext(OpenAPI spec) {
        this.spec = Objects.requireNonNull(spec, "OpenAPI spec cannot be null");
    }

    public OpenAPI getSpec() {
        return spec;
    }

    public void addRule(ValidationRule rule) {
        rules.add(rule);
    }

    public List<ValidationRule> getRules() {
        return List.copyOf(rules);
    }

    /**
     * Add path exception for a rule.
     *
     * @param rule Rule to except
     * @param pathPattern Path pattern (supports * wildcard)
     */
    public void addException(ValidationRule rule, String pathPattern) {
        var pattern = pathPatternToRegex(pathPattern);
        exceptions.computeIfAbsent(rule, k -> new HashSet<>()).add(pattern);
    }

    /**
     * Set justification for rule exceptions.
     *
     * @param rule Rule being excepted
     * @param justification Documented reason for exception
     */
    public void setJustification(ValidationRule rule, String justification) {
        justifications.put(rule, justification);
    }

    /**
     * Check if a violation is excepted.
     *
     * @param rule Rule that generated violation
     * @param location Violation location (JSON path)
     * @return true if excepted, false otherwise
     */
    public boolean isExcepted(ValidationRule rule, String location) {
        var patterns = exceptions.get(rule);
        if (patterns == null) {
            return false;
        }

        return patterns.stream().anyMatch(p -> p.matcher(location).matches());
    }

    /**
     * Get justification for rule exception.
     *
     * @param rule Rule being excepted
     * @return Justification or null if not set
     */
    public String getJustification(ValidationRule rule) {
        return justifications.get(rule);
    }

    private Pattern pathPatternToRegex(String pathPattern) {
        // Handle wildcards: /* matches any path
        if (pathPattern.equals("/*")) {
            return Pattern.compile(".*");
        }

        // If pattern starts with /, assume it's a path pattern
        if (pathPattern.startsWith("/")) {
            // Convert /v1/health to paths\.\/v1\/health
            // Convert /v1/* to paths\.\/v1\/.*
            var regex = "paths\\." + pathPattern.replace("/", "\\/").replace("*", ".*");
            return Pattern.compile(regex);
        }

        // Otherwise, treat as literal pattern with wildcard support
        var regex = pathPattern.replace("*", ".*");
        return Pattern.compile(regex);
    }
}
