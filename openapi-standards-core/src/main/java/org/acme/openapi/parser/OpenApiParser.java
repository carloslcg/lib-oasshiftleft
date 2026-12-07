package org.acme.openapi.parser;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;

/** Wrapper around Swagger Parser for loading OpenAPI specs. */
public final class OpenApiParser {

    private static final ParseOptions PARSE_OPTIONS = new ParseOptions();

    static {
        PARSE_OPTIONS.setResolve(true); // Resolve $ref references
        PARSE_OPTIONS.setResolveFully(true); // Fully expand all refs
    }

    private OpenApiParser() {}

    /**
     * Parse OpenAPI spec from file path.
     *
     * @param specPath Path to YAML or JSON file
     * @return Parsed OpenAPI object
     * @throws OpenApiParseException if parsing fails
     */
    public static OpenAPI parse(String specPath) {
        var result = new OpenAPIV3Parser().readLocation(specPath, null, PARSE_OPTIONS);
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
        try (var is = OpenApiParser.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new OpenApiParseException("Resource not found: " + resourcePath);
            }

            var content = new String(is.readAllBytes());
            var result = new OpenAPIV3Parser().readContents(content, null, PARSE_OPTIONS);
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
        var result = new OpenAPIV3Parser().readLocation(url, null, PARSE_OPTIONS);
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
