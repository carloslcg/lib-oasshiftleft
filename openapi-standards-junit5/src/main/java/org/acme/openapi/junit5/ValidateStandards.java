package org.acme.openapi.junit5;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.acme.openapi.standards.ApiConvention;

/**
 * Annotation to configure which OpenAPI standards to validate.
 *
 * <p>Use with {@link OpenApiSpec} to enable automatic validation of OpenAPI specifications during
 * test execution.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * @OpenApiSpec("/api-spec.yaml")
 * @ValidateStandards(
 *     structural = true,
 *     operational = true,
 *     security = true,
 *     documentation = true
 * )
 * class ComprehensiveApiStandardsTest {
 *
 *     @Test
 *     void apiShouldMeetAllStandards() {
 *         // All standard categories validated automatically
 *     }
 * }
 * }</pre>
 *
 * <p>Selective validation:
 *
 * <pre>{@code
 * @OpenApiSpec("/api-spec.yaml")
 * @ValidateStandards(security = true, documentation = true)
 * class SecurityAndDocsTest {
 *     // Only security and documentation standards validated
 * }
 * }</pre>
 *
 * @see OpenApiSpec
 * @see OpenApiStandardsExtension
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidateStandards {

    /**
     * Validate structural standards (resource naming, nesting, versioning, schemas).
     *
     * <p>Includes rules for:
     *
     * <ul>
     *   <li>Collection resources use plural nouns
     *   <li>Path segments use kebab-case
     *   <li>Resource nesting depth limits
     *   <li>API versioning in paths
     *   <li>Schema definitions and naming
     * </ul>
     *
     * @return true to validate structural standards
     */
    boolean structural() default false;

    /**
     * Validate operational standards (HTTP methods, status codes, pagination, caching).
     *
     * <p>Includes rules for:
     *
     * <ul>
     *   <li>HTTP method semantics (GET is safe, POST returns 201, etc.)
     *   <li>Appropriate status code usage
     *   <li>Error response format
     *   <li>Pagination support
     *   <li>Caching headers
     * </ul>
     *
     * @return true to validate operational standards
     */
    boolean operational() default false;

    /**
     * Validate security standards (authentication, HTTPS, rate limiting, CORS).
     *
     * <p>Includes rules for:
     *
     * <ul>
     *   <li>Endpoints require authentication by default
     *   <li>Production servers use HTTPS
     *   <li>No sensitive data in URLs
     *   <li>Rate limiting headers
     *   <li>CORS configuration
     * </ul>
     *
     * @return true to validate security standards
     */
    boolean security() default false;

    /**
     * Validate documentation standards (info object, descriptions, examples).
     *
     * <p>Includes rules for:
     *
     * <ul>
     *   <li>Complete info object (title, version, description, contact, license)
     *   <li>All operations have descriptions
     *   <li>All operations have operation IDs
     *   <li>Request/response examples provided
     *   <li>Parameter descriptions
     * </ul>
     *
     * @return true to validate documentation standards
     */
    boolean documentation() default false;

    /**
     * Validate advanced REST standards (webhooks, callbacks, HATEOAS, idempotency, bulk
     * operations).
     *
     * @return true to validate advanced REST standards
     */
    boolean advanced() default false;

    /**
     * Validate all standard categories.
     *
     * <p>Equivalent to setting {@code structural=true, operational=true, security=true,
     * documentation=true}.
     *
     * <p>This is a convenience flag that overrides individual category settings.
     *
     * @return true to validate all standards
     */
    boolean all() default false;

    /**
     * API design convention profile to apply.
     *
     * <p>Defaults to {@link ApiConvention#INDITEX}, which is applied automatically when no
     * individual category flags ({@code structural}, {@code operational}, {@code security}, {@code
     * documentation}, {@code advanced}, {@code all}) are explicitly enabled.
     *
     * @return API convention profile
     */
    ApiConvention convention() default ApiConvention.INDITEX;

    /**
     * Path patterns to except from validation.
     *
     * <p>Supports wildcards:
     *
     * <pre>{@code
     * @ValidateStandards(
     *     security = true,
     *     except = {"/health", "/metrics", "/v1/public/*"}
     * )
     * }</pre>
     *
     * @return array of path patterns to except
     */
    String[] except() default {};

    /**
     * Justification for exceptions.
     *
     * <p>Documents why certain paths are excepted from validation:
     *
     * <pre>{@code
     * @ValidateStandards(
     *     security = true,
     *     except = {"/health", "/metrics"},
     *     justification = "Public monitoring endpoints required for observability"
     * )
     * }</pre>
     *
     * @return justification for exceptions
     */
    String justification() default "";
}
