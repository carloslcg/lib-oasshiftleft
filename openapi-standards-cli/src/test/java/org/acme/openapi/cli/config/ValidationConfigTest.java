package org.acme.openapi.cli.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ValidationConfigTest {

    @Test
    void shouldTestAccessorsAndDefaults() {
        ValidationConfig config = new ValidationConfig();

        // Defaults
        assertThat(config.isFailOnWarnings()).isFalse();
        assertThat(config.getDefaultFormat()).isEqualTo("text");

        config.setDisabledRules(Set.of("rule1"));
        assertThat(config.getDisabledRules()).containsExactly("rule1");

        config.setFailOnWarnings(true);
        assertThat(config.isFailOnWarnings()).isTrue();

        config.setDefaultFormat("json");
        assertThat(config.getDefaultFormat()).isEqualTo("json");

        config.setRuleParameters(Map.of("key", "value"));
        assertThat(config.getRuleParameters()).containsEntry("key", "value");
    }

    @Test
    void shouldHandleNullCollections() {
        ValidationConfig config = new ValidationConfig();

        config.setDisabledRules(null);
        assertThat(config.getDisabledRules()).isEmpty();

        config.setRuleParameters(null);
        assertThat(config.getRuleParameters()).isEmpty();
    }

    @Test
    void shouldCheckIfRuleIsEnabled() {
        ValidationConfig config = new ValidationConfig();
        config.setDisabledRules(Set.of("rule1"));

        assertThat(config.isRuleEnabled("rule1")).isFalse();
        assertThat(config.isRuleEnabled("rule2")).isTrue();
    }

    @Test
    void shouldGetParametersWithDefaults() {
        ValidationConfig config = new ValidationConfig();
        config.setRuleParameters(
                Map.of(
                        "rule1.intParam", 42,
                        "rule1.strParam", "test",
                        "rule1.boolParam", true,
                        "rule1.badIntParam", "not-an-int",
                        "rule1.badBoolParam", "not-a-bool"));

        // Integer params
        assertThat(config.getIntParameter("rule1", "intParam", 0)).isEqualTo(42);
        assertThat(config.getIntParameter("rule1", "missing", 10)).isEqualTo(10);
        assertThat(config.getIntParameter("rule1", "badIntParam", 10))
                .isEqualTo(10); // Not a Number

        // String params
        assertThat(config.getStringParameter("rule1", "strParam", "def")).isEqualTo("test");
        assertThat(config.getStringParameter("rule1", "missing", "def")).isEqualTo("def");

        // Boolean params
        assertThat(config.getBooleanParameter("rule1", "boolParam", false)).isTrue();
        assertThat(config.getBooleanParameter("rule1", "missing", true)).isTrue();
        assertThat(config.getBooleanParameter("rule1", "badBoolParam", true))
                .isTrue(); // Not a Boolean
    }
}
