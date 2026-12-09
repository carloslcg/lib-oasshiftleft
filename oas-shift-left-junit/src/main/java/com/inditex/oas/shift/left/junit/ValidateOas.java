package com.inditex.oas.shift.left.junit;

import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.ValidationScore;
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
 * separate {@code @Test} annotation is required. Test methods may optionally declare {@link
 * ValidationScore} and/or {@link io.swagger.v3.oas.models.OpenAPI} parameters to inspect the result
 * directly:
 *
 * <pre>{@code
 * class ApiContractTest {
 *
 *     @ValidateOas
 *     void apiConformsToInditexStandards() {
 *         // Auto-discovers openapi.yml (or openapi.yaml) and validates against ApiConvention.INDITEX
 *     }
 *
 *     @ValidateOas(mustOnly = true, minGrade = ValidationScore.Grade.A)
 *     void apiMeetsReleaseBar(ValidationScore score) {
 *         // Enforces zero MUST errors and at least Grade A
 *     }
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
     * Location of the OpenAPI specification (classpath resource starting with {@code /} or {@code
     * classpath:}, file path or {@code file:}, or HTTP/HTTPS URL). When omitted on a method,
     * inherits {@code value()} from the enclosing class's {@link ValidateOas} annotation; if still
     * empty, auto-discovers {@code openapi.yml} (falling back to {@code openapi.yaml}) from the
     * classpath or working directory.
     */
    String value() default "";

    /** Whether to resolve {@code $ref} references in the specification (default: {@code true}). */
    boolean resolveReferences() default true;

    /** Validate structural standards (resource naming, nesting, versioning, schemas). */
    boolean structural() default false;

    /** Validate operational standards (HTTP methods, status codes, pagination, caching). */
    boolean operational() default false;

    /** Validate security standards (authentication, HTTPS, sensitive data, CORS). */
    boolean security() default false;

    /** Validate documentation standards (info object, descriptions, operationIds). */
    boolean documentation() default false;

    /** Validate advanced REST standards (webhooks, callbacks, HATEOAS, idempotency, bulk). */
    boolean advanced() default false;

    /**
     * Validate all standard categories using the full {@link ApiConvention#INDITEX} profile (plus
     * advanced rules when {@link #advanced()} is also enabled).
     */
    boolean all() default false;

    /**
     * API design convention profile to apply when no explicit category flags are set. Defaults to
     * {@link ApiConvention#INDITEX}.
     */
    ApiConvention convention() default ApiConvention.INDITEX;

    /**
     * When {@code true}, fail only on {@code MUST} violations (allowing {@code SHOULD} warnings
     * unless {@link #minGrade()} is not met).
     */
    boolean mustOnly() default false;

    /**
     * Minimum required Inditex {@link ValidationScore.Grade}. When left at {@link
     * ValidationScore.Grade#D} and {@link #mustOnly()} is {@code false}, strict zero-violation mode
     * is enforced. When set above {@code D}, the test passes as long as the computed grade is at
     * least {@code minGrade} (and zero {@code MUST} errors if {@link #mustOnly()} is {@code true}).
     */
    ValidationScore.Grade minGrade() default ValidationScore.Grade.D;

    /** Path or location patterns to except from validation (supports {@code *} wildcards). */
    String[] except() default {};

    /** Documented justification for why paths are excepted from validation. */
    String justification() default "";

    /**
     * Optional baseline OpenAPI specification location (classpath resource, file path, or URL) to
     * check for breaking changes via {@code detectBreakingChangesAgainst(...)}.
     */
    String baseline() default "";
}
