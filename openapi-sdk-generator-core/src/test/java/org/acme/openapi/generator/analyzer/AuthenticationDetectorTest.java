package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("AuthenticationDetector")
class AuthenticationDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return none when spec is null")
    void shouldReturnNoneWhenSpecIsNull() {
        AuthenticationPattern result = AuthenticationDetector.detect(null);

        assertThat(result.hasAuthentication()).isFalse();
        assertThat(result.schemes()).isEmpty();
        assertThat(result.requiresAuthByDefault()).isFalse();
    }

    @Test
    @DisplayName("should return none when components are null")
    void shouldReturnNoneWhenComponentsAreNull() {
        OpenAPI spec = new OpenAPI();

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isFalse();
    }

    @Test
    @DisplayName("should return none when security schemes are null")
    void shouldReturnNoneWhenSecuritySchemesAreNull() {
        OpenAPI spec = new OpenAPI().components(new Components());

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isFalse();
    }

    @Test
    @DisplayName("should detect OAuth2 authentication")
    void shouldDetectOAuth2() {
        OpenAPI spec =
                createSpecWithSecurityScheme("oauth2Scheme", SecurityScheme.Type.OAUTH2, null);

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isTrue();
        assertThat(result.hasOAuth2()).isTrue();
        assertThat(result.schemes()).contains("oauth2");
    }

    @Test
    @DisplayName("should detect API key authentication")
    void shouldDetectApiKey() {
        OpenAPI spec =
                createSpecWithSecurityScheme("apiKeyScheme", SecurityScheme.Type.APIKEY, null);

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isTrue();
        assertThat(result.hasApiKey()).isTrue();
        assertThat(result.schemes()).contains("apikey");
    }

    @Test
    @DisplayName("should detect bearer token authentication")
    void shouldDetectBearerToken() {
        OpenAPI spec =
                createSpecWithSecurityScheme("bearerScheme", SecurityScheme.Type.HTTP, "bearer");

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isTrue();
        assertThat(result.hasBearer()).isTrue();
        assertThat(result.schemes()).contains("http", "bearer");
    }

    @Test
    @DisplayName("should detect multiple authentication schemes")
    void shouldDetectMultipleSchemes() {
        OpenAPI spec = new OpenAPI().components(new Components());

        // Add OAuth2
        SecurityScheme oauth2 = new SecurityScheme();
        oauth2.setType(SecurityScheme.Type.OAUTH2);
        spec.getComponents().addSecuritySchemes("oauth2", oauth2);

        // Add API Key
        SecurityScheme apiKey = new SecurityScheme();
        apiKey.setType(SecurityScheme.Type.APIKEY);
        spec.getComponents().addSecuritySchemes("apiKey", apiKey);

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isTrue();
        assertThat(result.hasOAuth2()).isTrue();
        assertThat(result.hasApiKey()).isTrue();
        assertThat(result.schemes()).contains("oauth2", "apikey");
    }

    @Test
    @DisplayName("should detect global security requirements")
    void shouldDetectGlobalSecurityRequirements() {
        OpenAPI spec = createSpecWithSecurityScheme("apiKey", SecurityScheme.Type.APIKEY, null);

        // Add global security requirement
        SecurityRequirement requirement = new SecurityRequirement();
        requirement.addList("apiKey");
        spec.setSecurity(List.of(requirement));

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.requiresAuthByDefault()).isTrue();
    }

    @Test
    @DisplayName("should return false for requiresAuthByDefault when no global security")
    void shouldReturnFalseWhenNoGlobalSecurity() {
        OpenAPI spec = createSpecWithSecurityScheme("apiKey", SecurityScheme.Type.APIKEY, null);

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isTrue();
        assertThat(result.requiresAuthByDefault()).isFalse();
    }

    @Test
    @DisplayName("should detect HTTP basic authentication")
    void shouldDetectHttpBasic() {
        OpenAPI spec = createSpecWithSecurityScheme("basicAuth", SecurityScheme.Type.HTTP, "basic");

        AuthenticationPattern result = AuthenticationDetector.detect(spec);

        assertThat(result.hasAuthentication()).isTrue();
        assertThat(result.schemes()).contains("http", "basic");
    }

    @Test
    @DisplayName("should use factory method none correctly")
    void shouldUseFactoryMethodNone() {
        AuthenticationPattern result = AuthenticationPattern.none();

        assertThat(result.hasAuthentication()).isFalse();
        assertThat(result.schemes()).isEmpty();
        assertThat(result.requiresAuthByDefault()).isFalse();
    }

    // Helper methods

    private OpenAPI createSpecWithSecurityScheme(
            String schemeName, SecurityScheme.Type type, String httpScheme) {
        OpenAPI spec = new OpenAPI().components(new Components());

        SecurityScheme scheme = new SecurityScheme();
        scheme.setType(type);
        if (httpScheme != null) {
            scheme.setScheme(httpScheme);
        }

        spec.getComponents().addSecuritySchemes(schemeName, scheme);
        return spec;
    }
}
