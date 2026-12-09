package com.inditex.oas.shift.left.standards;

import com.inditex.oas.shift.left.parser.OasParser;
import io.swagger.v3.oas.models.OpenAPI;

/**
 * Entry point for OpenAPI Shift-Left ({@code OAS<<}) validation. Provides a fluent API for
 * validating and scoring OpenAPI 3.x specifications locally.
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

    /**
     * Discover and load the default OpenAPI specification ({@code openapi.yml}, {@code
     * openapi.yaml}, {@code openapi-rest.yml}, or {@code openapi-rest.yaml}) from the classpath or
     * current working directory.
     *
     * @param resolveReferences whether to resolve {@code $ref} references during parsing
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromDefault(boolean resolveReferences) {
        var spec = OasParser.parseDefault(resolveReferences);
        return new StandardsBuilder(spec, "default (openapi.yml / openapi.yaml)");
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

    /**
     * Load OpenAPI specification from file path. Supports YAML and JSON formats.
     *
     * @param specPath Path to OpenAPI spec file
     * @param resolveReferences whether to resolve {@code $ref} references during parsing
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder from(String specPath, boolean resolveReferences) {
        var spec = OasParser.parse(specPath, resolveReferences);
        return new StandardsBuilder(spec, specPath);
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

    /**
     * Load OpenAPI specification from classpath resource.
     *
     * @param resourcePath Classpath resource path
     * @param resolveReferences whether to resolve {@code $ref} references during parsing
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromResource(String resourcePath, boolean resolveReferences) {
        var spec = OasParser.parseResource(resourcePath, resolveReferences);
        return new StandardsBuilder(spec, "classpath:" + resourcePath);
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

    /**
     * Load OpenAPI specification from URL.
     *
     * @param url URL to OpenAPI spec
     * @param resolveReferences whether to resolve {@code $ref} references during parsing
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromUrl(String url, boolean resolveReferences) {
        var spec = OasParser.parseUrl(url, resolveReferences);
        return new StandardsBuilder(spec, url);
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
