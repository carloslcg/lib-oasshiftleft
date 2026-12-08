package inditex.oasleft.parser;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Wrapper around Swagger Parser for loading OpenAPI specs. */
public final class OasParser {

    static final List<String> DEFAULT_FILENAMES = List.of("openapi.yml", "openapi.yaml");

    private static final ParseOptions RESOLVED_OPTIONS = createParseOptions(true);
    private static final ParseOptions UNRESOLVED_OPTIONS = createParseOptions(false);

    private OasParser() {}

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
                OasParser.class.getClassLoader(), normalized, resourcePath, resolveReferences);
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
     * Discover and parse the default OpenAPI specification ({@code openapi.yml}, falling back to
     * {@code openapi.yaml}) from the classpath or current working directory.
     *
     * @return Parsed OpenAPI object
     * @throws OasParseException if no default spec is found or parsing fails
     */
    public static OpenAPI parseDefault() {
        return parseDefault(true);
    }

    /**
     * Discover and parse the default OpenAPI specification ({@code openapi.yml}, falling back to
     * {@code openapi.yaml}) from the classpath or current working directory.
     *
     * @param resolveReferences Whether to resolve {@code $ref} references
     * @return Parsed OpenAPI object
     * @throws OasParseException if no default spec is found or parsing fails
     */
    public static OpenAPI parseDefault(boolean resolveReferences) {
        return parseDefault(Path.of(""), OasParser.class.getClassLoader(), resolveReferences);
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
        throw new OasParseException(
                "No default OpenAPI specification found. Looked for classpath:/openapi.yml,"
                        + " classpath:/openapi.yaml, openapi.yml, openapi.yaml. Specify a path"
                        + " explicitly via @ValidateOas(\"/path/to/spec.yaml\") or"
                        + " OasShiftLeft.fromResource(\"/path/to/spec.yaml\").");
    }

    private static OpenAPI parseResourceFromLoader(
            ClassLoader classLoader,
            String resourceName,
            String displayName,
            boolean resolveReferences) {
        try (var is = classLoader.getResourceAsStream(resourceName)) {
            if (is == null) {
                throw new OasParseException("Resource not found: " + displayName);
            }
            var content = new String(is.readAllBytes());
            var result =
                    new OpenAPIV3Parser()
                            .readContents(content, null, optionsFor(resolveReferences));
            return validateAndReturn(result, displayName);
        } catch (OasParseException e) {
            throw e;
        } catch (Exception e) {
            throw new OasParseException("Failed to parse resource: " + displayName, e);
        }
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
