package org.acme.openapi.standards.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.swagger.v3.oas.models.OpenAPI;
import java.util.List;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for exception handling patterns using the `.except()` fluent API.
 *
 * <p>Validates that the framework's exception mechanism works correctly with various regex
 * patterns, justifications, and edge cases. Tests ensure that rules can be selectively disabled for
 * specific paths or operations.
 *
 * @see org.acme.openapi.standards.StandardsBuilder
 * @see org.acme.openapi.engine.ExceptionalRule
 */
class ExceptionHandlingTest {

    // Basic Exception Patterns

    @Test
    void except_withWildcardPattern_shouldExcludeAllPaths() {
        // Exclude all paths - should pass even with violations in fixture
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .except("/*")
                                .validate());
    }

    @Test
    void except_withSpecificPathPattern_shouldExcludeOnlyMatchingPaths() {
        // Exclude only /user path - test that the exception works
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .except("paths\\./user")
                                .validate());
    }

    @Test
    void except_withRegexPattern_shouldMatchCorrectly() {
        // Use regex to exclude paths ending with specific patterns
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/versioning-violations.yaml")
                                .checkVersioning()
                                .except("paths\\..*")
                                .validate());
    }

    // Multiple Exceptions

    @Test
    void except_withMultiplePatterns_shouldExcludeAll() {
        // Test that multiple .except() calls accumulate
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .except("paths\\./user")
                                .except("paths\\./user_profiles")
                                .validate());
    }

    // Exception with Justification

    @Test
    void except_withJustification_shouldStoreReason() {
        // Exceptions with justifications should work the same way
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .except("/*")
                                .withJustification("Development environment")
                                .validate());
    }

    @Test
    void except_withJustificationForMultipleRules_shouldApplyToAll() {
        // Justification should apply to multiple exception patterns
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                .checkSecurity()
                                .productionServersMustUseHttps()
                                .except("/*")
                                .withJustification("Legacy system migration in progress")
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .except("paths\\./v1/users.get")
                                .except("paths\\./v1/auth.post")
                                .except("paths\\./v1/users/\\{userId\\}/ssn/\\{ssn\\}.get")
                                .withJustification("All endpoints excepted for testing")
                                .validate());
    }

    // Edge Cases

    @Test
    void except_withEmptyPattern_shouldNotAffectValidation() {
        // Empty exception pattern should not exclude anything
        // Use the builder directly to call getViolations
        var builder = OpenApiStandards.fromResource("/fixtures/invalid-api.yaml");
        builder.checkResourceNaming().collectionsMustUsePluralNouns().except("");

        // Should still have violations since empty pattern matches nothing
        assertThat(builder.getViolations()).isNotEmpty();
    }

    @Test
    void except_withNonMatchingPattern_shouldNotAffectViolations() {
        // Pattern that doesn't match any paths should not change violation count
        var builder = OpenApiStandards.fromResource("/fixtures/invalid-api.yaml");
        builder.checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .except("paths\\./nonexistent-path");

        // Should still have original violations
        assertThat(builder.getViolations()).isNotEmpty();
    }

    // Complex Scenarios

    @Test
    void except_acrossMultipleCheckers_shouldWorkIndependently() {
        // Each checker's exceptions should be independent
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                .checkResourceNaming()
                                .collectionsMustUsePluralNouns()
                                .except("/*")
                                .checkResourceNaming()
                                .pathSegmentsMustUseKebabCase()
                                .except("/*")
                                .validate());
    }

    @Test
    void except_withPartialPathMatching_shouldExcludeCorrectly() {
        // Test partial path matching with regex - exclude all paths with sensitive data
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                .checkSecurity()
                                .noSensitiveDataInUrls()
                                .except("paths\\./v1/users/.*ssn.*")
                                .except("paths\\./v1/auth")
                                .except("paths\\./v1/users")
                                .validate());
    }

    @Test
    void except_withLiteralBracesAndSubPathLocations_shouldMatchWithoutRegexEscaping() {
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .except("/v1/users", "/v1/auth", "/v1/users/{userId}/ssn/{ssn}")
                                .validate());
    }

    @Test
    void exceptionalRule_shouldSupportTerminalAndChainingMethodsDirectly() {
        var violations =
                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .getViolations();

        assertThat(violations).isNotEmpty();

        var isValid =
                OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .isValid();

        assertThat(isValid).isTrue();

        var emptySpec = new OpenAPI();
        var withCustom =
                OpenApiStandards.from(emptySpec)
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns()
                        .checkStatusCodes()
                        .onlyStandardHttpStatusCodes()
                        .checkSorting()
                        .usesSortParameter()
                        .checkContentNegotiation()
                        .allEndpointsSupportJson()
                        .checkCors()
                        .noWildcardOriginWithCredentials()
                        .checkWebhook()
                        .webhookSecurityValidation()
                        .checkCallback()
                        .callbackSchemaValidation()
                        .checkFiltering()
                        .allFilterParametersDocumented()
                        .checkHateoas()
                        .linksFollowRFC8288()
                        .checkIdempotency()
                        .idempotentOperationsDocumented()
                        .checkBulkOperations()
                        .bulkRequestsHaveLimits()
                        .checkCustom("alwaysPass", spec -> List.of())
                        .checkCustom(spec -> List.of())
                        .isValid();

        assertThat(withCustom).isTrue();

        var rule =
                OpenApiStandards.from(emptySpec)
                        .checkResourceNaming()
                        .collectionsMustUsePluralNouns();
        assertThat(rule.detectBreakingChanges()).isNotNull();
        assertThat(rule.isValid(emptySpec)).isTrue();
        assertThat(rule.getViolations(emptySpec)).isEmpty();
        assertThatNoException().isThrownBy(() -> rule.validate(emptySpec));
    }

    @Test
    void validationException_shouldIncludeDocumentedJustifications() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/invalid-api.yaml")
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .except("/*")
                                        .withJustification("Local development server uses HTTP")
                                        .checkResourceNaming()
                                        .collectionsMustUsePluralNouns()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getMessage())
                .contains("Documented Exceptions")
                .contains("productionServersMustUseHttps")
                .contains("Local development server uses HTTP");
    }
}
