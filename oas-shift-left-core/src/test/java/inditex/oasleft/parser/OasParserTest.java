package inditex.oasleft.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import inditex.oasleft.standards.OasShiftLeft;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OasParserTest {

    private static final String MINIMAL_SPEC =
            """
            openapi: 3.0.3
            info:
              title: %s
              version: 1.0.0
            paths: {}
            """;

    @Test
    void parseDefault_shouldPreferClasspathOpenApiYmlOverYaml(@TempDir Path tempDir)
            throws Exception {
        Files.writeString(tempDir.resolve("openapi.yml"), MINIMAL_SPEC.formatted("From YML"));
        Files.writeString(tempDir.resolve("openapi.yaml"), MINIMAL_SPEC.formatted("From YAML"));

        try (var loader = new URLClassLoader(new URL[] {tempDir.toUri().toURL()}, null)) {
            var spec = OasParser.parseDefault(tempDir.resolve("empty"), loader, true);
            assertThat(spec.getInfo().getTitle()).isEqualTo("From YML");
        }
    }

    @Test
    void parseDefault_shouldFallbackToClasspathOpenApiYaml(@TempDir Path tempDir) throws Exception {
        Files.writeString(tempDir.resolve("openapi.yaml"), MINIMAL_SPEC.formatted("From YAML"));

        try (var loader = new URLClassLoader(new URL[] {tempDir.toUri().toURL()}, null)) {
            var spec = OasParser.parseDefault(tempDir.resolve("empty"), loader, true);
            assertThat(spec.getInfo().getTitle()).isEqualTo("From YAML");
        }
    }

    @Test
    void parseDefault_shouldFallbackToFilesystemOpenApiYmlAndYaml(@TempDir Path tempDir)
            throws Exception {
        var emptyLoader = new URLClassLoader(new URL[0], null);
        try (emptyLoader) {
            Files.writeString(tempDir.resolve("openapi.yaml"), MINIMAL_SPEC.formatted("File YAML"));
            var yamlSpec = OasParser.parseDefault(tempDir, emptyLoader, true);
            assertThat(yamlSpec.getInfo().getTitle()).isEqualTo("File YAML");

            Files.writeString(tempDir.resolve("openapi.yml"), MINIMAL_SPEC.formatted("File YML"));
            var ymlSpec = OasParser.parseDefault(tempDir, emptyLoader, true);
            assertThat(ymlSpec.getInfo().getTitle()).isEqualTo("File YML");
        }
    }

    @Test
    void fromDefault_whenNoDefaultSpecExists_shouldThrowHelpfulException() {
        assertThatThrownBy(OasShiftLeft::fromDefault)
                .isInstanceOf(OasParseException.class)
                .hasMessageContaining("openapi.yml")
                .hasMessageContaining("openapi.yaml");
    }
}
