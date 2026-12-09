package com.inditex.oas.shift.left.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inditex.oas.shift.left.standards.OasShiftLeft;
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
    void parseDefault_shouldDiscoverInditexOpenApiRestYmlAndResolveJfrogErrorSchemasOffline(
            @TempDir Path tempDir) throws Exception {
        var emptyLoader = new URLClassLoader(new URL[0], null);
        var apiDir = Files.createDirectories(tempDir.resolve("apis/catalog/rest"));
        Files.writeString(
                apiDir.resolve("openapi-rest.yml"),
                """
                openapi: 3.0.3
                x-itx-generator: api-design-skill
                info:
                  title: Catalog Inditex API
                  version: 1.0.0
                paths:
                  /products:
                    get:
                      responses:
                        '400':
                          description: Bad Request
                          content:
                            application/problem+json:
                              schema:
                                $ref: "https://inditex.jfrog.io/artifactory/apischemas-public/apidsg/rest/default-error-utils/0.1.1/schemas/errors.yml#/BadRequest400"
                """);

        try (var loader = new URLClassLoader(new URL[] {apiDir.toUri().toURL()}, emptyLoader)) {
            var spec = OasParser.parseDefault(tempDir, emptyLoader, true);
            assertThat(spec.getInfo().getTitle()).isEqualTo("Catalog Inditex API");
            var errSchema =
                    spec.getPaths()
                            .get("/products")
                            .getGet()
                            .getResponses()
                            .get("400")
                            .getContent()
                            .get("application/problem+json")
                            .getSchema();
            assertThat(errSchema).isNotNull();
            assertThat(errSchema.getProperties()).containsKeys("status", "title", "detail");

            var fromClasspath = OasParser.parseDefault(tempDir.resolve("empty"), loader, true);
            assertThat(fromClasspath.getInfo().getTitle()).isEqualTo("Catalog Inditex API");
        }
    }

    @Test
    void fromDefault_whenNoDefaultSpecExists_shouldThrowHelpfulException() {
        assertThatThrownBy(OasShiftLeft::fromDefault)
                .isInstanceOf(OasParseException.class)
                .hasMessageContaining("openapi.yml")
                .hasMessageContaining("openapi.yaml");
    }

    @Test
    void parseDefault_shouldUseThreadContextClassLoaderAndResolveRelativeExternalRefs(
            @TempDir Path tempDir) throws Exception {
        Files.writeString(
                tempDir.resolve("common.yaml"),
                """
                components:
                  schemas:
                    Item:
                      type: object
                      properties:
                        id:
                          type: string
                """);
        Files.writeString(
                tempDir.resolve("openapi.yml"),
                """
                openapi: 3.0.3
                info:
                  title: External Ref API
                  version: 1.0.0
                paths:
                  /v1/items:
                    get:
                      responses:
                        '200':
                          description: OK
                          content:
                            application/json:
                              schema:
                                $ref: './common.yaml#/components/schemas/Item'
                """);

        var previous = Thread.currentThread().getContextClassLoader();
        try (var loader = new URLClassLoader(new URL[] {tempDir.toUri().toURL()}, previous)) {
            Thread.currentThread().setContextClassLoader(loader);
            var spec = OasParser.parseDefault(true);
            assertThat(spec.getInfo().getTitle()).isEqualTo("External Ref API");
            var responseSchema =
                    spec.getPaths()
                            .get("/v1/items")
                            .getGet()
                            .getResponses()
                            .get("200")
                            .getContent()
                            .get("application/json")
                            .getSchema();
            assertThat(responseSchema.getProperties().containsKey("id")).isTrue();
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }
    }
}
