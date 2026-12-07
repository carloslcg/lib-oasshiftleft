package org.acme.openapi.cli.formatters;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.acme.openapi.violations.Violation;

/** Formats violations as JSON for machine processing. */
public class JsonFormatter implements ViolationFormatter {

    private final Gson gson;

    public JsonFormatter() {
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    @Override
    public String format(List<Violation> violations, String specFileName) {
        Map<String, Object> result = new HashMap<>();

        result.put("file", specFileName);
        result.put("valid", violations.isEmpty());
        result.put("violationCount", violations.size());

        List<Map<String, String>> violationsList =
                violations.stream().map(this::violationToMap).toList();

        result.put("violations", violationsList);

        return gson.toJson(result);
    }

    private Map<String, String> violationToMap(Violation v) {
        Map<String, String> map = new HashMap<>();
        map.put("rule", v.ruleName());
        map.put("description", v.ruleDescription());
        map.put("location", v.location());
        map.put("problem", v.actualValue());
        map.put("expected", v.expectedValue());
        map.put("suggestion", v.suggestion());

        // Determine severity
        String severity = v.ruleDescription().toUpperCase().contains("MUST") ? "error" : "warning";
        map.put("severity", severity);

        return map;
    }
}
