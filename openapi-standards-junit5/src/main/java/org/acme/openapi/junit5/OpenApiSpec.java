package org.acme.openapi.junit5;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Annotation to specify the location of an OpenAPI specification for validation.
 *
 * <p>Can be used on test classes or individual test methods to define which OpenAPI specification
 * to validate.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * @OpenApiSpec("/api-spec.yaml")
 * @ValidateStandards
 * class ApiStandardsTest {
 *
 *     @Test
 *     void apiShouldMeetStandards() {
 *         // Validation happens automatically via extension
 *     }
 * }
 * }</pre>
 *
 * <p>Supported location types:
 *
 * <ul>
 *   <li>Classpath resources: {@code "/petstore-api.yaml"}
 *   <li>File paths: {@code "src/main/resources/api.yaml"}
 *   <li>URLs: {@code "https://api.example.com/openapi.yaml"}
 * </ul>
 *
 * @see ValidateStandards
 * @see OpenApiStandardsExtension
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(OpenApiStandardsExtension.class)
public @interface OpenApiSpec {

    /**
     * Location of the OpenAPI specification.
     *
     * <p>Supports:
     *
     * <ul>
     *   <li>Classpath resources (prefix with {@code /}): {@code "/api-spec.yaml"}
     *   <li>File system paths: {@code "src/main/resources/api.yaml"}
     *   <li>HTTP/HTTPS URLs: {@code "https://example.com/api.yaml"}
     * </ul>
     *
     * @return spec location
     */
    String value();

    /**
     * Whether to resolve {@code $ref} references in the spec.
     *
     * <p>Default is {@code true} (resolve all references).
     *
     * @return true to resolve references
     */
    boolean resolveReferences() default true;
}
