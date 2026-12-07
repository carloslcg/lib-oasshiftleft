package org.acme.openapi.generator;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ManifestoJavaGenerator")
class ManifestoJavaGeneratorTest implements WithAssertions {

    private ManifestoJavaGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new ManifestoJavaGenerator();
    }

    @Test
    @DisplayName("should have correct generator name")
    void shouldHaveCorrectGeneratorName() {
        assertThat(generator.getName()).isEqualTo("manifesto-java");
    }

    @Test
    @DisplayName("should provide help text")
    void shouldProvideHelpText() {
        String help = generator.getHelp();

        assertThat(help)
                .isNotNull()
                .isNotBlank()
                .containsIgnoringCase("manifesto")
                .containsIgnoringCase("java");
    }

    @Test
    @DisplayName("should configure output folder")
    void shouldConfigureOutputFolder() {
        assertThat(generator.getOutputDir()).contains("manifesto-java");
    }

    @Test
    @DisplayName("should have model template configured")
    void shouldHaveModelTemplateConfigured() {
        assertThat(generator.modelTemplateFiles()).containsKey("model.mustache");
    }

    @Test
    @DisplayName("should have api template configured")
    void shouldHaveApiTemplateConfigured() {
        assertThat(generator.apiTemplateFiles()).containsKey("api.mustache");
    }

    @Test
    @DisplayName("should extend AbstractJavaCodegen")
    void shouldExtendAbstractJavaCodegen() {
        assertThat(generator)
                .isInstanceOf(org.openapitools.codegen.languages.AbstractJavaCodegen.class);
    }
}
