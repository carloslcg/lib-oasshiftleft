package inditex.oasleft.standards;

import inditex.oasleft.parser.OasParser;
import io.swagger.v3.oas.models.OpenAPI;

/**
 * Entry point for OpenAPI standards validation. Provides fluent API for validating OpenAPI
 * specifications.
 */
public final class OasShiftLeft {

    private OasShiftLeft() {}

    /**
     * Discover and load the default OpenAPI specification ({@code openapi.yml}, falling back to
     * {@code openapi.yaml}) from the classpath or current working directory.
     *
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromDefault() {
        return fromDefault(true);
    }

    public static StandardsBuilder fromDefault(boolean resolveReferences) {
        var spec = OasParser.parseDefault(resolveReferences);
        return new StandardsBuilder(spec);
    }

    /**
     * Load OpenAPI specification from file path. Supports YAML and JSON formats.
     *
     * @param specPath Path to OpenAPI spec file
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder from(String specPath) {
        return from(specPath, true);
    }

    public static StandardsBuilder from(String specPath, boolean resolveReferences) {
        var spec = OasParser.parse(specPath, resolveReferences);
        return new StandardsBuilder(spec);
    }

    /**
     * Load OpenAPI specification from classpath resource.
     *
     * @param resourcePath Classpath resource path
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromResource(String resourcePath) {
        return fromResource(resourcePath, true);
    }

    public static StandardsBuilder fromResource(String resourcePath, boolean resolveReferences) {
        var spec = OasParser.parseResource(resourcePath, resolveReferences);
        return new StandardsBuilder(spec);
    }

    /**
     * Load OpenAPI specification from URL.
     *
     * @param url URL to OpenAPI spec
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromUrl(String url) {
        return fromUrl(url, true);
    }

    public static StandardsBuilder fromUrl(String url, boolean resolveReferences) {
        var spec = OasParser.parseUrl(url, resolveReferences);
        return new StandardsBuilder(spec);
    }

    /**
     * Use pre-parsed OpenAPI object.
     *
     * @param spec OpenAPI specification object
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder from(OpenAPI spec) {
        return new StandardsBuilder(spec);
    }
}
