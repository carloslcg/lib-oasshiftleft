package com.inditex.oas.shift.left.standards;

import com.inditex.oas.shift.left.rules.ValidationRule;
import io.swagger.v3.oas.models.OpenAPI;
import java.util.*;
import java.util.regex.Pattern;

/** Context for validation execution. Holds spec, rules, exceptions, and configuration. */
public final class ValidationContext {

    private final OpenAPI spec;
    private final List<ValidationRule> rules = new ArrayList<>();
    private final Map<ValidationRule, Set<Pattern>> exceptions = new HashMap<>();
    private final Map<ValidationRule, String> justifications = new HashMap<>();
    private final Set<Pattern> globalExceptions = new HashSet<>();
    private String globalJustification;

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

    public void addGlobalException(String pathPattern) {
        globalExceptions.add(pathPatternToRegex(pathPattern));
    }

    public void setGlobalJustification(String justification) {
        this.globalJustification = justification;
    }

    /**
     * Check if a violation is excepted.
     *
     * @param rule Rule that generated violation
     * @param location Violation location (JSON path)
     * @return true if excepted, false otherwise
     */
    public boolean isExcepted(ValidationRule rule, String location) {
        if (globalExceptions.stream().anyMatch(p -> p.matcher(location).matches())) {
            return true;
        }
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
        return justifications.getOrDefault(rule, globalJustification);
    }

    public Map<String, String> getJustificationsByRuleName() {
        var byName = new LinkedHashMap<String, String>();
        if (globalJustification != null && !globalJustification.isEmpty()) {
            byName.put("*", globalJustification);
        }
        for (var entry : justifications.entrySet()) {
            byName.put(entry.getKey().name(), entry.getValue());
        }
        return Collections.unmodifiableMap(byName);
    }

    private Pattern pathPatternToRegex(String pathPattern) {
        if (pathPattern.equals("/*")) {
            return Pattern.compile(".*");
        }

        if (pathPattern.startsWith("/")) {
            var parts = pathPattern.split("\\*", -1);
            var escaped = new StringBuilder("paths\\.");
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) {
                    escaped.append(".*");
                }
                if (!parts[i].isEmpty()) {
                    escaped.append(Pattern.quote(parts[i]));
                }
            }
            escaped.append("(\\..+)?");
            return Pattern.compile(escaped.toString());
        }

        var regex = pathPattern.replace("*", ".*");
        if (!pathPattern.isEmpty() && !regex.endsWith(".*")) {
            regex += "(\\..+)?";
        }
        return Pattern.compile(regex);
    }
}
