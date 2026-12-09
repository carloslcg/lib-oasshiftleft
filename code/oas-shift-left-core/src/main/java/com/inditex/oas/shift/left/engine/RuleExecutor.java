package com.inditex.oas.shift.left.engine;

import com.inditex.oas.shift.left.rules.RequirementLevel;
import com.inditex.oas.shift.left.standards.ValidationContext;
import com.inditex.oas.shift.left.violations.Violation;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Executes validation rules against an OpenAPI specification. */
public final class RuleExecutor {

    private RuleExecutor() {}

    /**
     * Execute all registered validation rules in parallel.
     *
     * @param context Validation context with spec and rules
     * @return List of violations tagged with each rule's {@link RequirementLevel}
     */
    public static List<Violation> execute(ValidationContext context) {
        return context.getRules().parallelStream()
                .flatMap(rule ->
                        rule.validate(context.getSpec()).stream()
                                .filter(v -> !context.isExcepted(rule, v.location()))
                                .map(v -> v.withLevel(rule.level())))
                .toList();
    }

    /**
     * Execute all registered rules once and partition non-excepted violations by {@link
     * RequirementLevel}.
     *
     * @param context Validation context with spec and rules
     * @return Map of requirement level to violations
     */
    public static Map<RequirementLevel, List<Violation>> executeByLevel(ValidationContext context) {
        var byLevel = new EnumMap<RequirementLevel, List<Violation>>(RequirementLevel.class);
        for (var level : RequirementLevel.values()) {
            byLevel.put(level, new ArrayList<>());
        }
        var results =
                context.getRules().parallelStream()
                        .map(rule ->
                                Map.entry(
                                        rule.level(),
                                        rule.validate(context.getSpec()).stream()
                                                .filter(v ->
                                                        !context.isExcepted(rule, v.location()))
                                                .map(v -> v.withLevel(rule.level()))
                                                .toList()))
                        .toList();
        for (var entry : results) {
            byLevel.get(entry.getKey()).addAll(entry.getValue());
        }
        return byLevel;
    }

    /**
     * Execute only registered rules matching the given {@link RequirementLevel}.
     *
     * @param context Validation context with spec and rules
     * @param level Requirement level to filter by (MUST, SHOULD, MAY)
     * @return List of violations for rules at that level
     */
    public static List<Violation> execute(ValidationContext context, RequirementLevel level) {
        return context.getRules().parallelStream()
                .filter(rule -> rule.level() == level)
                .flatMap(rule ->
                        rule.validate(context.getSpec()).stream()
                                .filter(v -> !context.isExcepted(rule, v.location()))
                                .map(v -> v.withLevel(rule.level())))
                .toList();
    }
}
