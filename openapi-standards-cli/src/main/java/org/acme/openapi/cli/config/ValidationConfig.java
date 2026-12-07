package org.acme.openapi.cli.config;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Configuration model for OpenAPI Standards validation.
 *
 * <p>Allows customizing validation behavior through configuration files.
 */
public class ValidationConfig {

    private Set<String> disabledRules = new HashSet<>();
    private Map<String, Object> ruleParameters = new HashMap<>();
    private boolean failOnWarnings = false;
    private String defaultFormat = "text";

    public Set<String> getDisabledRules() {
        return disabledRules;
    }

    public void setDisabledRules(Set<String> disabledRules) {
        this.disabledRules = disabledRules != null ? disabledRules : new HashSet<>();
    }

    public Map<String, Object> getRuleParameters() {
        return ruleParameters;
    }

    public void setRuleParameters(Map<String, Object> ruleParameters) {
        this.ruleParameters = ruleParameters != null ? ruleParameters : new HashMap<>();
    }

    public boolean isFailOnWarnings() {
        return failOnWarnings;
    }

    public void setFailOnWarnings(boolean failOnWarnings) {
        this.failOnWarnings = failOnWarnings;
    }

    public String getDefaultFormat() {
        return defaultFormat;
    }

    public void setDefaultFormat(String defaultFormat) {
        this.defaultFormat = defaultFormat;
    }

    public boolean isRuleEnabled(String ruleName) {
        return !disabledRules.contains(ruleName);
    }

    public Object getRuleParameter(String ruleName, String paramName) {
        return ruleParameters.get(ruleName + "." + paramName);
    }

    public Integer getIntParameter(String ruleName, String paramName, int defaultValue) {
        Object value = getRuleParameter(ruleName, paramName);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }

    public String getStringParameter(String ruleName, String paramName, String defaultValue) {
        Object value = getRuleParameter(ruleName, paramName);
        return value != null ? value.toString() : defaultValue;
    }

    public Boolean getBooleanParameter(String ruleName, String paramName, boolean defaultValue) {
        Object value = getRuleParameter(ruleName, paramName);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return defaultValue;
    }
}
