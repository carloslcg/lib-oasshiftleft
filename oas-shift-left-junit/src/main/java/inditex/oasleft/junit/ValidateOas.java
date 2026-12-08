package inditex.oasleft.junit;

import inditex.oasleft.standards.ApiConvention;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Single annotation to declare and validate an OpenAPI specification in JUnit.
 *
 * <p>When placed on a method, {@code @ValidateOas} is meta-annotated with {@link Test}, so no
 * separate {@code @Test} annotation is required:
 *
 * <pre>{@code
 * class ApiContractTest {
 *
 *     @ValidateOas
 *     void apiConformsToInditexStandards() {
 *         // Auto-discovers openapi.yml (or openapi.yaml) and validates against ApiConvention.INDITEX
 *     }
 * }
 * }</pre>
 *
 * <p>Can also be placed on a test class to validate once before all tests or to share a base
 * specification across method-level {@code @ValidateOas} checks:
 *
 * <pre>{@code
 * @ValidateOas("/petstore-api.yaml")
 * class SelectiveApiContractTest {
 *
 *     @ValidateOas(structural = true)
 *     void structuralStandards() {}
 *
 *     @ValidateOas(security = true, except = {"/health"}, justification = "Public health probe")
 *     void securityStandards() {}
 * }
 * }</pre>
 *
 * @see OasShiftLeftExtension
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Test
@ExtendWith(OasShiftLeftExtension.class)
public @interface ValidateOas {

    /**
     * Location of the OpenAPI specification (classpath resource starting with {@code /}, file path,
     * or HTTP/HTTPS URL). When omitted on a method, inherits {@code value()} from the enclosing
     * class's {@link ValidateOas} annotation; if still empty, auto-discovers {@code openapi.yml}
     * (falling back to {@code openapi.yaml}) from the classpath or working directory.
     *
     * @return OpenAPI specification location
     */
    String value() default "";

    /**
     * Whether to resolve {@code $ref} references in the specification (default: {@code true}).
     *
     * @return true to resolve references
     */
    boolean resolveReferences() default true;

    /**
     * Validate structural standards (resource naming, nesting, versioning, schemas).
     *
     * @return true to validate structural standards
     */
    boolean structural() default false;

    /**
     * Validate operational standards (HTTP methods, status codes, pagination, caching).
     *
     * @return true to validate operational standards
     */
    boolean operational() default false;

    /**
     * Validate security standards (authentication, HTTPS, sensitive data, CORS).
     *
     * @return true to validate security standards
     */
    boolean security() default false;

    /**
     * Validate documentation standards (info object, descriptions, operationIds).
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
     * Validate all standard categories ({@code structural}, {@code operational}, {@code security},
     * {@code documentation}).
     *
     * @return true to validate all standard categories
     */
    boolean all() default false;

    /**
     * API design convention profile to apply when no explicit category flags are set. Defaults to
     * {@link ApiConvention#INDITEX}.
     *
     * @return API convention profile
     */
    ApiConvention convention() default ApiConvention.INDITEX;

    /**
     * Path or location patterns to except from validation (supports {@code *} wildcards).
     *
     * @return array of path patterns to except
     */
    String[] except() default {};

    /**
     * Documented justification for why paths are excepted from validation.
     *
     * @return justification for exceptions
     */
    String justification() default "";
}
