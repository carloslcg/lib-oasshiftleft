package org.acme.openapi.generator;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ManifestoJavaGenerator Integration Tests")
class ManifestoJavaGeneratorIntegrationTest implements WithAssertions {

    @Test
    @DisplayName("should analyze manifesto-compliant OpenAPI spec and inject patterns")
    void shouldAnalyzeManifestoCompliantSpec() {
        // Given: A manifesto-compliant OpenAPI specification
        OpenAPI spec = createManifestoCompliantSpec();

        // When: Generator processes the spec
        ManifestoJavaGenerator generator = new ManifestoJavaGenerator();
        generator.setOpenAPI(spec);
        generator.processOpts();

        // Then: Pattern detection results are injected into template context
        assertThat(generator.additionalProperties())
                .as("manifestoPatterns should be injected")
                .containsKey("manifestoPatterns");

        assertThat((Boolean) generator.additionalProperties().get("hasErrorSchema"))
                .as("hasErrorSchema flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("hasPagination"))
                .as("hasPagination flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("hasVersioning"))
                .as("hasVersioning flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("hasAuthentication"))
                .as("hasAuthentication flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("hasRateLimiting"))
                .as("hasRateLimiting flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("hasETagSupport"))
                .as("hasETagSupport flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("uriConventionsConsistent"))
                .as("uriConventionsConsistent flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("resourceNamingCompliant"))
                .as("resourceNamingCompliant flag should be true")
                .isTrue();

        assertThat(
                        (Boolean)
                                generator
                                        .additionalProperties()
                                        .get("documentationQualityMeetsThreshold"))
                .as("documentationQualityMeetsThreshold flag should be true")
                .isTrue();

        assertThat((Boolean) generator.additionalProperties().get("isManifestoCompliant"))
                .as("isManifestoCompliant flag should be true")
                .isTrue();
    }

    @Test
    @DisplayName("should detect non-compliant OpenAPI spec and inject pattern results")
    void shouldDetectNonCompliantSpec() {
        // Given: A non-compliant OpenAPI specification (minimal spec)
        OpenAPI spec = createNonCompliantSpec();

        // When: Generator processes the spec
        ManifestoJavaGenerator generator = new ManifestoJavaGenerator();
        generator.setOpenAPI(spec);
        generator.processOpts();

        // Then: Pattern detection results reflect non-compliance
        assertThat(generator.additionalProperties())
                .as("manifestoPatterns should be injected")
                .containsKey("manifestoPatterns");

        assertThat((Boolean) generator.additionalProperties().get("hasErrorSchema"))
                .as("hasErrorSchema flag should be false")
                .isFalse();

        assertThat((Boolean) generator.additionalProperties().get("hasPagination"))
                .as("hasPagination flag should be false")
                .isFalse();

        assertThat((Boolean) generator.additionalProperties().get("hasVersioning"))
                .as("hasVersioning flag should be false")
                .isFalse();

        assertThat((Boolean) generator.additionalProperties().get("isManifestoCompliant"))
                .as("isManifestoCompliant flag should be false")
                .isFalse();
    }

    @Test
    @DisplayName("should handle empty OpenAPI spec gracefully")
    void shouldHandleEmptySpec() {
        // Given: An empty OpenAPI specification (no paths, no components)
        OpenAPI spec = new OpenAPI();
        spec.setInfo(new Info().title("Empty API").version("1.0.0"));

        // When: Generator processes the empty spec
        ManifestoJavaGenerator generator = new ManifestoJavaGenerator();
        generator.setOpenAPI(spec);
        generator.processOpts();

        // Then: Pattern detection defaults to "none" without throwing exceptions
        assertThat(generator.additionalProperties())
                .as("manifestoPatterns should be injected")
                .containsKey("manifestoPatterns");

        assertThat((Boolean) generator.additionalProperties().get("hasErrorSchema"))
                .as("hasErrorSchema flag should be false for empty spec")
                .isFalse();

        assertThat((Boolean) generator.additionalProperties().get("isManifestoCompliant"))
                .as("isManifestoCompliant flag should be false for empty spec")
                .isFalse();
    }

    // Helper methods

    private OpenAPI createManifestoCompliantSpec() {
        OpenAPI spec = new OpenAPI();

        // Info with complete documentation (Section 13)
        Contact contact = new Contact().name("API Support").email("support@example.com");
        Info info =
                new Info()
                        .title("User Management API")
                        .version("1.0.0")
                        .description("RESTful API for managing users")
                        .contact(contact);
        spec.setInfo(info);

        // Server with versioning (Section 1.3)
        Server server = new Server().url("https://api.example.com/v1");
        spec.setServers(List.of(server));

        // Components with error schema (Section 4.1) and security (Section 9.1)
        Components components = new Components();

        // Error schema with examples for documentation quality
        Schema<?> errorSchema = new Schema<>();
        errorSchema.setType("object");
        errorSchema.addProperty("code", new Schema<>().type("string"));
        errorSchema.addProperty("message", new Schema<>().type("string"));
        errorSchema.setExample("{\"code\": \"VALIDATION_ERROR\", \"message\": \"Invalid input\"}");
        components.addSchemas("Error", errorSchema);

        // User schema with examples for documentation quality
        Schema<?> userSchema = new Schema<>();
        userSchema.setType("object");
        userSchema.addProperty("id", new Schema<>().type("string"));
        userSchema.addProperty("name", new Schema<>().type("string"));
        userSchema.addProperty("email", new Schema<>().type("string"));
        userSchema.setExample(
                "{\"id\": \"123\", \"name\": \"John Doe\", \"email\": \"john@example.com\"}");
        components.addSchemas("User", userSchema);

        // Security scheme
        SecurityScheme oauth2 =
                new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .description("OAuth2 authentication");
        components.addSecuritySchemes("oauth2", oauth2);

        spec.setComponents(components);

        // Global security requirement (Section 9.1)
        SecurityRequirement securityRequirement = new SecurityRequirement();
        securityRequirement.addList("oauth2");
        spec.setSecurity(List.of(securityRequirement));

        // Paths with plural collections (Section 1.1), kebab-case (Section 1.2)
        Paths paths = new Paths();

        // GET /users with pagination, rate limiting, ETag
        Operation getUsers = new Operation();
        getUsers.setOperationId("listUsers");
        getUsers.setDescription("Retrieve a paginated list of users");

        // Pagination parameters (Section 5.1)
        getUsers.addParametersItem(
                new io.swagger.v3.oas.models.parameters.QueryParameter()
                        .name("limit")
                        .schema(new Schema<>().type("integer")));
        getUsers.addParametersItem(
                new io.swagger.v3.oas.models.parameters.QueryParameter()
                        .name("offset")
                        .schema(new Schema<>().type("integer")));

        // 200 response with rate limit headers (Section 10.1) and ETag (Section 8.1)
        ApiResponse okResponse = new ApiResponse();
        okResponse.addHeaderObject(
                "X-RateLimit-Limit", new Header().schema(new Schema<>().type("integer")));
        okResponse.addHeaderObject(
                "X-RateLimit-Remaining", new Header().schema(new Schema<>().type("integer")));
        okResponse.addHeaderObject(
                "X-RateLimit-Reset", new Header().schema(new Schema<>().type("integer")));
        okResponse.addHeaderObject("ETag", new Header().schema(new Schema<>().type("string")));

        // 429 Too Many Requests (Section 10.1)
        ApiResponse tooManyRequests =
                new ApiResponse()
                        .description("Too many requests")
                        .addHeaderObject(
                                "Retry-After", new Header().schema(new Schema<>().type("integer")));

        ApiResponses responses =
                new ApiResponses()
                        .addApiResponse("200", okResponse)
                        .addApiResponse("429", tooManyRequests);
        getUsers.setResponses(responses);

        PathItem usersPath = new PathItem().get(getUsers);
        paths.addPathItem("/users", usersPath);

        spec.setPaths(paths);

        return spec;
    }

    private OpenAPI createNonCompliantSpec() {
        OpenAPI spec = new OpenAPI();

        // Minimal info (no contact, no description)
        Info info = new Info().title("Test API").version("1.0");
        spec.setInfo(info);

        // No versioning
        Server server = new Server().url("https://api.example.com");
        spec.setServers(List.of(server));

        // No error schema, no security

        // Path with singular resource name (non-compliant)
        Paths paths = new Paths();
        Operation getUser = new Operation();
        getUser.setOperationId("getUser");

        PathItem userPath = new PathItem().get(getUser);
        paths.addPathItem("/user", userPath);

        spec.setPaths(paths);

        return spec;
    }
}
