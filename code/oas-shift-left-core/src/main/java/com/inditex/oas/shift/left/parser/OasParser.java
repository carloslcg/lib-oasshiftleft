package com.inditex.oas.shift.left.parser;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/** Wrapper around Swagger Parser for loading OpenAPI specs. */
public final class OasParser {

    static final List<String> DEFAULT_FILENAMES =
            List.of("openapi.yml", "openapi.yaml", "openapi-rest.yml", "openapi-rest.yaml");

    private static final String JFROG_ERROR_SCHEMA_MARKER =
            "inditex.jfrog.io/artifactory/apischemas-public/apidsg/rest/default-error-utils/";
    private static final Pattern JFROG_ERROR_SCHEMA_URL_PATTERN =
            Pattern.compile(
                    "https?://inditex\\.jfrog\\.io/artifactory/apischemas-public/apidsg/rest/default-error-utils/[^/\"'\\s]+/schemas/errors\\.yml");

    private static final ParseOptions RESOLVED_OPTIONS = createParseOptions(true);
    private static final ParseOptions UNRESOLVED_OPTIONS = createParseOptions(false);
    private static final Path BUNDLED_ERRORS_PATH = initBundledErrorsPath();

    private OasParser() {}

    private static Path initBundledErrorsPath() {
        try (var in = OasParser.class.getResourceAsStream("/inditex-schemas/errors.yml")) {
            if (in == null) {
                return null;
            }
            var tempFile = Files.createTempFile("oas-shift-left-inditex-errors-", ".yml");
            tempFile.toFile().deleteOnExit();
            Files.write(tempFile, in.readAllBytes());
            return tempFile.toAbsolutePath();
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to initialize bundled Inditex error schemas", e);
        }
    }

    private static ParseOptions createParseOptions(boolean resolveReferences) {
        var options = new ParseOptions();
        options.setResolve(resolveReferences);
        options.setResolveFully(resolveReferences);
        return options;
    }

    private static ParseOptions optionsFor(boolean resolveReferences) {
        return resolveReferences ? RESOLVED_OPTIONS : UNRESOLVED_OPTIONS;
    }

    /**
     * Parse OpenAPI spec from file path.
     *
     * @param specPath Path to YAML or JSON file
     * @return Parsed OpenAPI object
     * @throws OasParseException if parsing fails
     */
    public static OpenAPI parse(String specPath) {
        return parse(specPath, true);
    }

    /**
     * Parse OpenAPI spec from file path with configurable {@code $ref} resolution.
     *
     * @param specPath Path to YAML or JSON file
     * @param resolveReferences Whether to resolve {@code $ref} references
     * @return Parsed OpenAPI object
     * @throws OasParseException if parsing fails
     */
    public static OpenAPI parse(String specPath, boolean resolveReferences) {
        if (!specPath.startsWith("http://") && !specPath.startsWith("https://")) {
            var candidate = Path.of(specPath);
            if (Files.isRegularFile(candidate)) {
                try {
                    var content = Files.readString(candidate, StandardCharsets.UTF_8);
                    if (content.contains(JFROG_ERROR_SCHEMA_MARKER)) {
                        var rewritten = rewriteBundledInditexRefs(content);
                        var result =
                                new OpenAPIV3Parser()
                                        .readContents(
                                                rewritten,
                                                null,
                                                optionsFor(resolveReferences),
                                                candidate.toAbsolutePath().toString());
                        return validateAndReturn(result, specPath);
                    }
                } catch (IOException ignored) {
                    // Fall back to standard readLocation
                }
            }
        }
        var result =
                new OpenAPIV3Parser().readLocation(specPath, null, optionsFor(resolveReferences));
        return validateAndReturn(result, specPath);
    }

    /**
     * Parse OpenAPI spec from classpath resource.
     *
     * @param resourcePath Classpath resource path
     * @return Parsed OpenAPI object
     * @throws OasParseException if parsing fails
     */
    public static OpenAPI parseResource(String resourcePath) {
        return parseResource(resourcePath, true);
    }

    /**
     * Parse OpenAPI spec from classpath resource with configurable {@code $ref} resolution.
     *
     * @param resourcePath Classpath resource path
     * @param resolveReferences Whether to resolve {@code $ref} references
     * @return Parsed OpenAPI object
     * @throws OasParseException if parsing fails
     */
    public static OpenAPI parseResource(String resourcePath, boolean resolveReferences) {
        var normalized = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        return parseResourceFromLoader(
                resolveClassLoader(), normalized, resourcePath, resolveReferences);
    }

    /**
     * Parse OpenAPI spec from URL.
     *
     * @param url URL to YAML or JSON spec
     * @return Parsed OpenAPI object
     * @throws OasParseException if parsing fails
     */
    public static OpenAPI parseUrl(String url) {
        return parseUrl(url, true);
    }

    /**
     * Parse OpenAPI spec from URL with configurable {@code $ref} resolution.
     *
     * @param url URL to YAML or JSON spec
     * @param resolveReferences Whether to resolve {@code $ref} references
     * @return Parsed OpenAPI object
     * @throws OasParseException if parsing fails
     */
    public static OpenAPI parseUrl(String url, boolean resolveReferences) {
        return parse(url, resolveReferences);
    }

    /**
     * Discover and parse the default OpenAPI specification ({@code openapi.yml}, {@code
     * openapi.yaml}, or {@code openapi-rest.yml}) from the classpath or current working directory.
     *
     * @return Parsed OpenAPI object
     * @throws OasParseException if no default spec is found or parsing fails
     */
    public static OpenAPI parseDefault() {
        return parseDefault(true);
    }

    /**
     * Discover and parse the default OpenAPI specification from the classpath or current working
     * directory.
     *
     * @param resolveReferences Whether to resolve {@code $ref} references
     * @return Parsed OpenAPI object
     * @throws OasParseException if no default spec is found or parsing fails
     */
    public static OpenAPI parseDefault(boolean resolveReferences) {
        return parseDefault(Path.of(""), resolveClassLoader(), resolveReferences);
    }

    private static ClassLoader resolveClassLoader() {
        var tccl = Thread.currentThread().getContextClassLoader();
        return tccl != null ? tccl : OasParser.class.getClassLoader();
    }

    static OpenAPI parseDefault(Path baseDir, ClassLoader classLoader, boolean resolveReferences) {
        for (var filename : DEFAULT_FILENAMES) {
            if (classLoader.getResource(filename) != null) {
                return parseResourceFromLoader(
                        classLoader, filename, "/" + filename, resolveReferences);
            }
        }
        for (var filename : DEFAULT_FILENAMES) {
            var candidate = baseDir.resolve(filename);
            if (Files.isRegularFile(candidate)) {
                return parse(candidate.toString(), resolveReferences);
            }
        }
        var apisDir = baseDir.resolve("apis");
        if (Files.isDirectory(apisDir)) {
            try (var stream = Files.walk(apisDir, 4)) {
                var discovered =
                        stream.filter(Files::isRegularFile)
                                .filter(p -> {
                                    var fileName = p.getFileName();
                                    if (fileName == null) {
                                        return false;
                                    }
                                    var name = fileName.toString();
                                    return "openapi-rest.yml".equals(name)
                                            || "openapi-rest.yaml".equals(name);
                                })
                                .sorted(Comparator.comparing(Path::toString))
                                .findFirst();
                if (discovered.isPresent()) {
                    return parse(discovered.get().toString(), resolveReferences);
                }
            } catch (IOException ignored) {
                // Fall through to exception
            }
        }
        throw new OasParseException(
                "No default OpenAPI specification found. Looked for classpath:/openapi.yml,"
                        + " classpath:/openapi.yaml, classpath:/openapi-rest.yml, openapi.yml,"
                        + " openapi.yaml, openapi-rest.yml, and apis/**/openapi-rest.yml. Specify a"
                        + " path explicitly via @ValidateOas(\"/path/to/spec.yaml\") or"
                        + " OasShiftLeft.fromResource(\"/path/to/spec.yaml\").");
    }

    private static OpenAPI parseResourceFromLoader(
            ClassLoader classLoader,
            String resourceName,
            String displayName,
            boolean resolveReferences) {
        var resource = classLoader.getResource(resourceName);
        if (resource == null) {
            throw new OasParseException("Resource not found: " + displayName);
        }
        try (var in = resource.openStream()) {
            var content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            if (content.contains(JFROG_ERROR_SCHEMA_MARKER)) {
                var rewritten = rewriteBundledInditexRefs(content);
                var result =
                        new OpenAPIV3Parser()
                                .readContents(
                                        rewritten,
                                        null,
                                        optionsFor(resolveReferences),
                                        resource.toExternalForm());
                return validateAndReturn(result, displayName);
            }
        } catch (IOException ignored) {
            // Fall back to standard readLocation
        }
        var result =
                new OpenAPIV3Parser()
                        .readLocation(
                                resource.toExternalForm(), null, optionsFor(resolveReferences));
        return validateAndReturn(result, displayName);
    }

    static String rewriteBundledInditexRefs(String content) {
        if (BUNDLED_ERRORS_PATH == null) {
            return content;
        }
        return JFROG_ERROR_SCHEMA_URL_PATTERN
                .matcher(content)
                .replaceAll(BUNDLED_ERRORS_PATH.toString().replace("\\", "/"));
    }

    private static OpenAPI validateAndReturn(SwaggerParseResult result, String source) {
        if (result.getMessages() != null && !result.getMessages().isEmpty()) {
            throw new OasParseException(
                    "Failed to parse OpenAPI spec from "
                            + source
                            + ": "
                            + String.join(", ", result.getMessages()));
        }

        var spec = result.getOpenAPI();
        if (spec == null) {
            throw new OasParseException("No OpenAPI spec found in " + source);
        }

        return spec;
    }
}
