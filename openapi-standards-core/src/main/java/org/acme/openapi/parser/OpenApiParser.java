package org.acme.openapi.parser;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;

/** Wrapper around Swagger Parser for loading OpenAPI specs. */
public final class OpenApiParser {

    private static final ParseOptions RESOLVED_OPTIONS = createParseOptions(true);
    private static final ParseOptions UNRESOLVED_OPTIONS = createParseOptions(false);

    private OpenApiParser() {}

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
     * @throws OpenApiParseException if parsing fails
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
     * @throws OpenApiParseException if parsing fails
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
     * @throws OpenApiParseException if parsing fails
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
     * @throws OpenApiParseException if parsing fails
     */
    public static OpenAPI parseResource(String resourcePath, boolean resolveReferences) {
        try (var is = OpenApiParser.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new OpenApiParseException("Resource not found: " + resourcePath);
            }

            var content = new String(is.readAllBytes());
            var result =
                    new OpenAPIV3Parser()
                            .readContents(content, null, optionsFor(resolveReferences));
            return validateAndReturn(result, resourcePath);
        } catch (OpenApiParseException e) {
            throw e;
        } catch (Exception e) {
            throw new OpenApiParseException("Failed to parse resource: " + resourcePath, e);
        }
    }

    /**
     * Parse OpenAPI spec from URL.
     *
     * @param url URL to YAML or JSON spec
     * @return Parsed OpenAPI object
     * @throws OpenApiParseException if parsing fails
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
     * @throws OpenApiParseException if parsing fails
     */
    public static OpenAPI parseUrl(String url, boolean resolveReferences) {
        var result = new OpenAPIV3Parser().readLocation(url, null, optionsFor(resolveReferences));
        return validateAndReturn(result, url);
    }

    private static OpenAPI validateAndReturn(SwaggerParseResult result, String source) {
        if (result.getMessages() != null && !result.getMessages().isEmpty()) {
            throw new OpenApiParseException(
                    "Failed to parse OpenAPI spec from "
                            + source
                            + ": "
                            + String.join(", ", result.getMessages()));
        }

        var spec = result.getOpenAPI();
        if (spec == null) {
            throw new OpenApiParseException("No OpenAPI spec found in " + source);
        }

        return spec;
    }
}
