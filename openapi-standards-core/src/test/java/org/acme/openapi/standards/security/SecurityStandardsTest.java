package org.acme.openapi.standards.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import java.util.List;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/**
 * Tests for security standards validation rules.
 *
 * <p>Validates that APIs follow security best practices: HTTPS enforcement, authentication
 * requirements, secure authentication methods, and protection of sensitive data in URLs.
 *
 * @see org.acme.openapi.rules.SecurityRules
 * @see org.acme.openapi.checkers.SecurityChecker
 */
class SecurityStandardsTest {

    // Rule: productionServersMustUseHttps

    @Test
    void productionServersMustUseHttps_withHttpServer_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                        .checkSecurity()
                                        .productionServersMustUseHttps()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("productionServersMustUseHttps");
    }

    @Test
    void productionServersMustUseHttps_withHttpsServer_shouldPass() {
        // Servers using HTTPS should pass
        OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                .checkSecurity()
                .productionServersMustUseHttps()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: allEndpointsRequireAuthByDefault

    @Test
    void allEndpointsRequireAuthByDefault_withUnsecuredEndpoint_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                        .checkSecurity()
                                        .allEndpointsRequireAuthByDefault()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("allEndpointsRequireAuthByDefault");
    }

    @Test
    void allEndpointsRequireAuthByDefault_withGlobalSecurity_shouldPass() {
        // APIs with global security should pass
        OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .validate();

        var publicAndSecuredPaths =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/public",
                                                new PathItem()
                                                        .get(new Operation().security(List.of())))
                                        .addPathItem(
                                                "/v1/secured",
                                                new PathItem()
                                                        .get(
                                                                new Operation()
                                                                        .addSecurityItem(
                                                                                new SecurityRequirement()
                                                                                        .addList(
                                                                                                "bearer",
                                                                                                List
                                                                                                        .of())))));
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(publicAndSecuredPaths)
                                .checkSecurity()
                                .allEndpointsRequireAuthByDefault()
                                .validate());
    }

    // Rule: noBasicAuthOverHttp

    @Test
    void noBasicAuthOverHttp_withBasicAuthOnHttp_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                        .checkSecurity()
                                        .noBasicAuthOverHttp()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("noBasicAuthOverHttp");
    }

    @Test
    void noBasicAuthOverHttp_withBasicAuthOnHttps_shouldPass() {
        // Basic auth over HTTPS should pass
        OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                .checkSecurity()
                .noBasicAuthOverHttp()
                .validate();

        // No exception thrown = test passes
    }

    // Rule: noSensitiveDataInUrls

    @Test
    void noSensitiveDataInUrls_withPasswordInQuery_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                        .checkSecurity()
                                        .noSensitiveDataInUrls()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .isNotEmpty()
                .extracting("ruleName")
                .contains("noSensitiveDataInUrls");
    }

    @Test
    void noSensitiveDataInUrls_withSsnInPath_shouldReportViolation() {
        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.fromResource("/fixtures/security-violations.yaml")
                                        .checkSecurity()
                                        .noSensitiveDataInUrls()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations()).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void noSensitiveDataInUrls_withSecureParameters_shouldPass() {
        // APIs without sensitive data in URLs should pass
        OpenApiStandards.fromResource("/fixtures/valid-api.yaml")
                .checkSecurity()
                .noSensitiveDataInUrls()
                .validate();

        // No exception thrown = test passes
    }
}
