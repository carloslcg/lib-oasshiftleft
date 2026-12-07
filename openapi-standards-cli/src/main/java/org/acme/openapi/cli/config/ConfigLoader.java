package org.acme.openapi.cli.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;

/** Loads validation configuration from YAML files. */
public class ConfigLoader {

    private static final String[] CONFIG_FILE_NAMES = {
        ".openapi-standards.yaml",
        ".openapi-standards.yml",
        "openapi-standards.yaml",
        "openapi-standards.yml"
    };

    /**
     * Load configuration from default locations.
     *
     * <p>Searches for config files in order: 1. Current directory 2. User home directory 3. Returns
     * default config if none found
     *
     * @return Loaded configuration or default if not found
     */
    public static ValidationConfig loadConfig() {
        // Try current directory first
        for (var fileName : CONFIG_FILE_NAMES) {
            var file = new File(fileName);
            if (file.exists() && file.isFile()) {
                try {
                    return loadFromFile(file);
                } catch (IOException e) {
                    System.err.println(
                            "Warning: Failed to load config from "
                                    + fileName
                                    + ": "
                                    + e.getMessage());
                }
            }
        }

        // Try user home directory
        var userHome = System.getProperty("user.home");
        if (userHome != null) {
            for (var fileName : CONFIG_FILE_NAMES) {
                var file = new File(userHome, fileName);
                if (file.exists() && file.isFile()) {
                    try {
                        return loadFromFile(file);
                    } catch (IOException e) {
                        System.err.println(
                                "Warning: Failed to load config from "
                                        + file
                                        + ": "
                                        + e.getMessage());
                    }
                }
            }
        }

        // Return default config
        return new ValidationConfig();
    }

    /**
     * Load configuration from specific file.
     *
     * @param configFile Configuration file to load
     * @return Loaded configuration
     * @throws IOException if file cannot be read or parsed
     */
    public static ValidationConfig loadFromFile(File configFile) throws IOException {
        var yaml = new Yaml();
        try (var fis = new FileInputStream(configFile)) {
            Map<String, Object> data = yaml.load(fis);
            return parseConfig(data);
        }
    }

    @SuppressWarnings("unchecked")
    private static ValidationConfig parseConfig(Map<String, Object> data) {
        var config = new ValidationConfig();

        if (data == null) {
            return config;
        }

        // Parse disabled rules
        if (data.containsKey("disabledRules")) {
            var disabledRules = data.get("disabledRules");
            if (disabledRules instanceof List) {
                var rules = new HashSet<String>();
                for (var rule : (List<?>) disabledRules) {
                    if (rule != null) {
                        rules.add(rule.toString());
                    }
                }
                config.setDisabledRules(rules);
            }
        }

        // Parse rule parameters
        if (data.containsKey("ruleParameters")) {
            var ruleParams = data.get("ruleParameters");
            if (ruleParams instanceof Map) {
                var flatParams = new LinkedHashMap<String, Object>();
                flattenMap("", (Map<String, Object>) ruleParams, flatParams);
                config.setRuleParameters(flatParams);
            }
        }

        // Parse fail on warnings
        if (data.containsKey("failOnWarnings")) {
            var failOnWarnings = data.get("failOnWarnings");
            if (failOnWarnings instanceof Boolean) {
                config.setFailOnWarnings((Boolean) failOnWarnings);
            }
        }

        // Parse default format
        if (data.containsKey("defaultFormat")) {
            var defaultFormat = data.get("defaultFormat");
            if (defaultFormat != null) {
                config.setDefaultFormat(defaultFormat.toString());
            }
        }

        return config;
    }

    /**
     * Flatten nested map structure into dot-notation keys.
     *
     * <p>Example: {resourceNesting: {maxDepth: 3}} becomes {"resourceNesting.maxDepth": 3}
     */
    @SuppressWarnings("unchecked")
    private static void flattenMap(
            String prefix, Map<String, Object> map, Map<String, Object> result) {
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            var key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            var value = entry.getValue();

            if (value instanceof Map) {
                flattenMap(key, (Map<String, Object>) value, result);
            } else {
                result.put(key, value);
            }
        }
    }
}
