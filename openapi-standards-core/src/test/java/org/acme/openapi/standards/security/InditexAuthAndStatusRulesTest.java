package org.acme.openapi.standards.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.junit.jupiter.api.Test;

/** Tests for Inditex OAuth2/Auth hardening and HTTP status code semantics rules (Step 3). */
class InditexAuthAndStatusRulesTest {

    @Test
    void noInsecureOAuth2Flows_shouldRejectImplicitAndPasswordFlows() {
        var oauthScheme =
                new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(
                                new OAuthFlows()
                                        .implicit(new OAuthFlow())
                                        .password(new OAuthFlow()));
        var spec =
                new OpenAPI()
                        .components(new Components().addSecuritySchemes("oauth2", oauthScheme));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSecurity()
                                        .noInsecureOAuth2Flows()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("ruleName")
                .containsOnly("noInsecureOAuth2Flows");
    }

    @Test
    void noLegacyAuthSchemes_shouldRejectNegotiateAndOAuth1Schemes() {
        var negotiateScheme =
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("negotiate");
        var oauth1Scheme = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("OAuth");
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSecuritySchemes("negotiateAuth", negotiateScheme)
                                        .addSecuritySchemes("oauth1", oauth1Scheme));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSecurity()
                                        .noLegacyAuthSchemes()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("ruleName")
                .containsOnly("noLegacyAuthSchemes");
    }

    @Test
    void onlyIanaAuthSchemes_shouldRejectCustomNonIanaHttpAuthScheme() {
        var customScheme =
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("custom-proprietary");
        var bearerScheme = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer");
        var spec =
                new OpenAPI()
                        .components(
                                new Components()
                                        .addSecuritySchemes("custom", customScheme)
                                        .addSecuritySchemes("bearer", bearerScheme));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSecurity()
                                        .onlyIanaAuthSchemes()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("location")
                .containsExactly("components.securitySchemes.custom");
    }

    @Test
    void noEmptyGlobalSecurity_shouldRejectEmptySecurityRequirementObjectInGlobalSecurity() {
        var spec = new OpenAPI().addSecurityItem(new SecurityRequirement());

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSecurity()
                                        .noEmptyGlobalSecurity()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(1)
                .extracting("ruleName")
                .containsExactly("noEmptyGlobalSecurity");
    }

    @Test
    void oauth2ScopesAreDeclared_shouldDetectUndeclaredScopesInSecurityRequirements() {
        var scopes = new Scopes().addString("read:users", "Read users");
        var oauthScheme =
                new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().authorizationCode(new OAuthFlow().scopes(scopes)));
        var req =
                new SecurityRequirement().addList("oauth2", List.of("read:users", "admin:delete"));
        var opReq = new SecurityRequirement().addList("oauth2", List.of("write:users"));
        var spec =
                new OpenAPI()
                        .components(new Components().addSecuritySchemes("oauth2", oauthScheme))
                        .addSecurityItem(req)
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/users",
                                                new PathItem()
                                                        .post(
                                                                new Operation()
                                                                        .addSecurityItem(opReq))));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkSecurity()
                                        .oauth2ScopesAreDeclared()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("actualValue")
                .containsExactlyInAnyOrder("admin:delete", "write:users");
    }

    @Test
    void onlyStandardHttpStatusCodes_shouldRejectNonIanaStatusCodes() {
        var op =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse("200", new ApiResponse().description("OK"))
                                        .addApiResponse(
                                                "299",
                                                new ApiResponse().description("Custom status"))
                                        .addApiResponse(
                                                "499",
                                                new ApiResponse()
                                                        .description("Non-standard client error")));
        var spec =
                new OpenAPI().paths(new Paths().addPathItem("/v1/items", new PathItem().get(op)));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkStatusCodes()
                                        .onlyStandardHttpStatusCodes()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(2)
                .extracting("ruleName")
                .containsOnly("onlyStandardHttpStatusCodes");
    }

    @Test
    void statusCodesMatchHttpMethod_shouldReject201Or204OnGetAnd201OnDelete() {
        var getOp =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "201", new ApiResponse().description("Created"))
                                        .addApiResponse(
                                                "204",
                                                new ApiResponse().description("No Content")));
        var deleteOp =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "201", new ApiResponse().description("Created")));
        var spec =
                new OpenAPI()
                        .paths(
                                new Paths()
                                        .addPathItem(
                                                "/v1/items",
                                                new PathItem().get(getOp).delete(deleteOp)));

        var exception =
                catchThrowableOfType(
                        OpenApiValidationException.class,
                        () ->
                                OpenApiStandards.from(spec)
                                        .checkStatusCodes()
                                        .statusCodesMatchHttpMethod()
                                        .validate());

        assertThat(exception).isNotNull();
        assertThat(exception.getViolations())
                .hasSize(3)
                .extracting("ruleName")
                .containsOnly("statusCodesMatchHttpMethod");

        var validGet =
                new Operation()
                        .responses(
                                new ApiResponses()
                                        .addApiResponse(
                                                "200", new ApiResponse().description("OK")));
        var validSpec =
                new OpenAPI()
                        .paths(new Paths().addPathItem("/v1/items", new PathItem().get(validGet)));
        assertThatNoException()
                .isThrownBy(() ->
                        OpenApiStandards.from(validSpec)
                                .checkStatusCodes()
                                .statusCodesMatchHttpMethod()
                                .validate());
    }
}
