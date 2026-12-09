package com.inditex.oas.shift.left.junit;

import com.inditex.oas.shift.left.rules.RequirementLevel;
import com.inditex.oas.shift.left.rules.VersioningRules;
import com.inditex.oas.shift.left.standards.ApiConvention;
import com.inditex.oas.shift.left.standards.OasShiftLeft;
import com.inditex.oas.shift.left.standards.StandardsBuilder;
import com.inditex.oas.shift.left.standards.ValidationScore;
import com.inditex.oas.shift.left.violations.OasValidationException;
import com.inditex.oas.shift.left.violations.Violation;
import com.inditex.oas.shift.left.violations.ViolationFormatter;
import io.swagger.v3.oas.models.OpenAPI;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.junit.platform.commons.support.ReflectionSupport;

/**
 * JUnit extension for automatic OpenAPI Shift-Left ({@code OAS<<}) validation driven by {@link
 * ValidateOas}. Supports {@link ValidationScore} and {@link OpenAPI} parameter injection.
 *
 * @see ValidateOas
 */
public class OasShiftLeftExtension
        implements BeforeAllCallback, BeforeEachCallback, ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(OasShiftLeftExtension.class);
    private static final String RESULT_KEY = "validationResult";

    @Override
    public void beforeAll(ExtensionContext context) {
        context.getTestClass()
                .filter(this::hasClassLevelValidationTarget)
                .map(testClass -> testClass.getAnnotation(ValidateOas.class))
                .ifPresent(annotation -> {
                    var result = performValidation(ResolvedConfig.from(annotation, null));
                    context.getStore(NAMESPACE).put(RESULT_KEY, result);
                });
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        context.getTestMethod()
                .map(testMethod -> testMethod.getAnnotation(ValidateOas.class))
                .ifPresent(methodAnnotation -> {
                    var classAnnotation =
                            context.getRequiredTestClass().getAnnotation(ValidateOas.class);
                    var result =
                            performValidation(
                                    ResolvedConfig.from(methodAnnotation, classAnnotation));
                    context.getStore(NAMESPACE).put(RESULT_KEY, result);
                });
    }

    @Override
    public boolean supportsParameter(
            ParameterContext parameterContext, ExtensionContext extensionContext) {
        var type = parameterContext.getParameter().getType();
        return (type == ValidationScore.class || type == OpenAPI.class)
                && findStoredResult(extensionContext) != null;
    }

    @Override
    public Object resolveParameter(
            ParameterContext parameterContext, ExtensionContext extensionContext) {
        var result = findStoredResult(extensionContext);
        var type = parameterContext.getParameter().getType();
        return type == ValidationScore.class ? result.score() : result.spec();
    }

    private ValidationResult findStoredResult(ExtensionContext context) {
        return context.getStore(NAMESPACE).get(RESULT_KEY, ValidationResult.class);
    }

    private boolean hasClassLevelValidationTarget(Class<?> testClass) {
        if (!testClass.isAnnotationPresent(ValidateOas.class)) {
            return false;
        }
        return ReflectionSupport.findMethods(
                        testClass, this::isPlainJUnitTestMethod, HierarchyTraversalMode.TOP_DOWN)
                .stream()
                .findAny()
                .isPresent();
    }

    private boolean isPlainJUnitTestMethod(Method method) {
        if (method.isAnnotationPresent(ValidateOas.class)) {
            return false;
        }
        return AnnotationSupport.isAnnotated(method, Test.class)
                || AnnotationSupport.isAnnotated(method, TestTemplate.class)
                || AnnotationSupport.isAnnotated(method, TestFactory.class);
    }

    ValidationResult performValidation(ResolvedConfig config) {
        var builder = loadSpec(config.location(), config.resolveReferences());
        configureValidationRules(builder, config);

        var score = builder.score();
        if (score.totalRules() == 0 && config.baseline().isEmpty()) {
            builder.validate();
        }

        if (!config.baseline().isEmpty()) {
            var baselineSpec = loadSpec(config.baseline(), config.resolveReferences()).getSpec();
            var breakingViolations =
                    new VersioningRules.BreakingChangeRule()
                            .validate(baselineSpec, builder.getSpec());
            if (!breakingViolations.isEmpty()) {
                var combined = new ArrayList<Violation>(score.violations());
                combined.addAll(breakingViolations);
                throw new OasValidationException(
                        combined, buildJustifications(config), score, builder.getSpecSource());
            }
        }

        var standards = config.standards();
        var usesGradeGate = standards.minGrade() != ValidationScore.Grade.D;

        if (!standards.mustOnly() && !usesGradeGate) {
            if (!score.violations().isEmpty()) {
                throw new OasValidationException(
                        score.violations(),
                        buildJustifications(config),
                        score,
                        builder.getSpecSource());
            }
            return new ValidationResult(score, builder.getSpec());
        }

        if (standards.mustOnly() && score.errors() > 0) {
            var mustViolations =
                    score.violations().stream()
                            .filter(v -> v.level() == RequirementLevel.MUST)
                            .toList();
            throw new OasValidationException(
                    mustViolations, buildJustifications(config), score, builder.getSpecSource());
        }

        if (usesGradeGate && !score.grade().isAtLeast(standards.minGrade())) {
            var message =
                    String.format(
                            "Expected minimum grade %s, but scored %.2f / 100 (Grade %s)%n%n%s",
                            standards.minGrade().label(),
                            score.score(),
                            score.grade().label(),
                            ViolationFormatter.format(
                                    score.violations(),
                                    buildJustifications(config),
                                    score,
                                    builder.getSpecSource()));
            throw new OasValidationException(message, score.violations(), score);
        }

        return new ValidationResult(score, builder.getSpec());
    }

    private Map<String, String> buildJustifications(ResolvedConfig config) {
        return config.justification().isEmpty() ? Map.of() : Map.of("*", config.justification());
    }

    StandardsBuilder loadSpec(String location, boolean resolveReferences) {
        if (location.isEmpty()) {
            return OasShiftLeft.fromDefault(resolveReferences);
        }
        if (location.startsWith("classpath:")) {
            var resource = location.substring("classpath:".length());
            return OasShiftLeft.fromResource(
                    resource.startsWith("/") ? resource : "/" + resource, resolveReferences);
        }
        if (location.startsWith("file:")) {
            return OasShiftLeft.from(location.substring("file:".length()), resolveReferences);
        }
        if (location.startsWith("http://") || location.startsWith("https://")) {
            return OasShiftLeft.fromUrl(location, resolveReferences);
        }
        if (Files.isRegularFile(Path.of(location))) {
            return OasShiftLeft.from(location, resolveReferences);
        }
        return OasShiftLeft.fromResource(
                location.startsWith("/") ? location : "/" + location, resolveReferences);
    }

    private void configureValidationRules(StandardsBuilder builder, ResolvedConfig config) {
        var standards = config.standards();
        var hasExplicitCategories =
                standards.all()
                        || standards.structural()
                        || standards.operational()
                        || standards.security()
                        || standards.documentation()
                        || standards.advanced();

        if (!hasExplicitCategories) {
            if (standards.convention() != ApiConvention.NONE) {
                builder.withConvention(standards.convention());
            }
        } else if (standards.all()) {
            builder.withConvention(ApiConvention.INDITEX);
            if (standards.advanced()) {
                applyAdvancedRules(builder);
            }
        } else {
            if (standards.structural()) {
                applyStructuralRules(builder);
            }
            if (standards.operational()) {
                applyOperationalRules(builder);
            }
            if (standards.security()) {
                applySecurityRules(builder);
            }
            if (standards.documentation()) {
                applyDocumentationRules(builder);
            }
            if (standards.advanced()) {
                applyAdvancedRules(builder);
            }
        }

        if (config.except().length > 0) {
            builder.exceptAll(config.except());
            if (!config.justification().isEmpty()) {
                builder.withJustification(config.justification());
            }
        }
    }

    private void applyStructuralRules(StandardsBuilder builder) {
        builder.collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
                .maximumDepth(3)
                .checkVersioning()
                .noInlineSchemas()
                .allSchemasNamed()
                .queryParametersHaveSchema();
    }

    private void applyOperationalRules(StandardsBuilder builder) {
        builder.getMustBeSafeAndIdempotent()
                .getCannotHaveRequestBody()
                .postCreationReturns201WithLocation()
                .deleteMustBeIdempotent()
                .putMustReplaceEntireResource()
                .patchMustBePartialUpdate()
                .successResponsesMustUse2xx()
                .rateLimitMustIncludeRetryAfter()
                .serviceUnavailableMustIncludeRetryAfter()
                .validationErrorsIncludeFieldDetails()
                .collectionsSupportPagination()
                .allEndpointsSupportJson();
    }

    private void applySecurityRules(StandardsBuilder builder) {
        builder.productionServersMustUseHttps()
                .noBasicAuthOverHttp()
                .noSensitiveDataInUrls()
                .allEndpointsRequireAuthByDefault()
                .noWildcardOriginWithCredentials();
    }

    private void applyDocumentationRules(StandardsBuilder builder) {
        builder.infoObjectComplete()
                .allOperationsHaveDescriptions()
                .allOperationsHaveOperationId()
                .allSchemaPropertiesHaveDescriptions();
    }

    private void applyAdvancedRules(StandardsBuilder builder) {
        builder.webhookSecurityValidation()
                .callbackSchemaValidation()
                .includesLinkRelations()
                .linksFollowRFC8288()
                .mutationOperationsIncludeIdempotencyKey()
                .bulkRequestsHaveLimits();
    }

    record ValidationResult(ValidationScore score, OpenAPI spec) {}

    record ResolvedConfig(
            String location,
            String baseline,
            boolean resolveReferences,
            String[] except,
            String justification,
            ValidateOas standards) {

        static ResolvedConfig from(ValidateOas primary, ValidateOas fallback) {
            var location =
                    !primary.value().isEmpty()
                            ? primary.value()
                            : (fallback != null ? fallback.value() : "");
            var baseline =
                    !primary.baseline().isEmpty()
                            ? primary.baseline()
                            : (fallback != null ? fallback.baseline() : "");
            var resolveReferences =
                    primary.resolveReferences()
                            && (fallback == null || fallback.resolveReferences());
            var mergedExcept = new LinkedHashSet<String>();
            if (fallback != null) {
                mergedExcept.addAll(List.of(fallback.except()));
            }
            mergedExcept.addAll(List.of(primary.except()));
            var justification =
                    !primary.justification().isEmpty()
                            ? primary.justification()
                            : (fallback != null ? fallback.justification() : "");
            return new ResolvedConfig(
                    location,
                    baseline,
                    resolveReferences,
                    mergedExcept.toArray(String[]::new),
                    justification,
                    primary);
        }
    }
}
