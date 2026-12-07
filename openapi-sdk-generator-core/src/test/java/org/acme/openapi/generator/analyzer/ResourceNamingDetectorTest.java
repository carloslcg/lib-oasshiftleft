package org.acme.openapi.generator.analyzer;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ResourceNamingDetector")
class ResourceNamingDetectorTest implements WithAssertions {

    @Test
    @DisplayName("should return compliant when spec is null")
    void shouldReturnCompliantWhenSpecIsNull() {
        ResourceNamingPatterns result = ResourceNamingDetector.detect(null);

        assertThat(result.isCompliant()).isTrue();
        assertThat(result.nonCompliantPaths()).isEmpty();
    }

    @Test
    @DisplayName("should return compliant when paths are null")
    void shouldReturnCompliantWhenPathsAreNull() {
        OpenAPI spec = new OpenAPI();

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isTrue();
    }

    @Test
    @DisplayName("should detect compliant plural collection names")
    void shouldDetectCompliantPluralNames() {
        OpenAPI spec =
                createSpecWithPaths(
                        "/users", "/products", "/orders", "/users/{id}", "/products/{id}");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isTrue();
        assertThat(result.nonCompliantPaths()).isEmpty();
        assertThat(result.nonCompliantCount()).isZero();
    }

    @Test
    @DisplayName("should detect non-compliant singular collection names")
    void shouldDetectNonCompliantSingularNames() {
        OpenAPI spec = createSpecWithPaths("/user", "/product", "/order");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isFalse();
        assertThat(result.nonCompliantPaths())
                .containsExactlyInAnyOrder("/user", "/product", "/order");
        assertThat(result.nonCompliantCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("should ignore single resource paths with parameters")
    void shouldIgnoreSingleResourcePaths() {
        OpenAPI spec = createSpecWithPaths("/users/{id}", "/products/{productId}");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isTrue();
    }

    @Test
    @DisplayName("should detect mixed compliant and non-compliant paths")
    void shouldDetectMixedPaths() {
        OpenAPI spec = createSpecWithPaths("/users", "/user", "/products", "/product", "/orders");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isFalse();
        assertThat(result.nonCompliantPaths()).containsExactlyInAnyOrder("/user", "/product");
        assertThat(result.nonCompliantCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("should handle kebab-case resource names")
    void shouldHandleKebabCase() {
        OpenAPI spec = createSpecWithPaths("/user-profiles", "/order-items", "/user-profile");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isFalse();
        assertThat(result.nonCompliantPaths()).contains("/user-profile");
    }

    @Test
    @DisplayName("should handle snake_case resource names")
    void shouldHandleSnakeCase() {
        OpenAPI spec = createSpecWithPaths("/user_profiles", "/order_items", "/user_profile");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isFalse();
        assertThat(result.nonCompliantPaths()).contains("/user_profile");
    }

    @Test
    @DisplayName("should recognize irregular plurals")
    void shouldRecognizeIrregularPlurals() {
        OpenAPI spec = createSpecWithPaths("/people", "/children", "/data");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isTrue();
    }

    @Test
    @DisplayName("should handle nested resource paths")
    void shouldHandleNestedPaths() {
        OpenAPI spec =
                createSpecWithPaths(
                        "/users/{userId}/orders",
                        "/users/{userId}/order",
                        "/products/{id}/reviews");

        ResourceNamingPatterns result = ResourceNamingDetector.detect(spec);

        assertThat(result.isCompliant()).isFalse();
        assertThat(result.nonCompliantPaths()).contains("/users/{userId}/order");
    }

    @Test
    @DisplayName("should use factory method compliant correctly")
    void shouldUseFactoryMethodCompliant() {
        ResourceNamingPatterns result = ResourceNamingPatterns.compliant();

        assertThat(result.isCompliant()).isTrue();
        assertThat(result.nonCompliantPaths()).isEmpty();
        assertThat(result.nonCompliantCount()).isZero();
    }

    // Helper method

    private OpenAPI createSpecWithPaths(String... paths) {
        OpenAPI spec = new OpenAPI().paths(new Paths());

        for (String path : paths) {
            spec.getPaths().addPathItem(path, new PathItem());
        }

        return spec;
    }
}
