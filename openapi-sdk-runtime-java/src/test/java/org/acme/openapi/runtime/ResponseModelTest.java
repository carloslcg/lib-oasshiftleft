package org.acme.openapi.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import org.junit.jupiter.api.Test;

class ResponseModelTest {

    @Test
    void shouldCreateCreatedResponse() {
        URI location = URI.create("https://api.example.com/items/1");
        CreatedResponse<String> response = CreatedResponse.of("id-1", location);

        assertThat(response.getData()).isEqualTo("id-1");
        assertThat(response.getLocation()).isPresent().contains(location);
        assertThat(response.hasLocation()).isTrue();
        assertThat(response.getResourceId()).isPresent().contains("1");

        // Test with string location
        CreatedResponse<String> responseStr =
                CreatedResponse.of("id-2", "https://api.example.com/items/2");
        assertThat(responseStr.getResourceId()).isPresent().contains("2");

        // Test without location
        CreatedResponse<String> noLoc = CreatedResponse.withoutLocation("id-3");
        assertThat(noLoc.hasLocation()).isFalse();
        assertThat(noLoc.getResourceId()).isEmpty();

        // Test with null string location
        CreatedResponse<String> nullLoc = CreatedResponse.of("id-4", (String) null);
        assertThat(nullLoc.hasLocation()).isFalse();
    }

    @Test
    void shouldCreateETagResponse() {
        ETagResponse<String> response = ETagResponse.of("data", "W/\"tag-123\"");

        assertThat(response.getData()).isEqualTo("data");
        assertThat(response.getETag()).isPresent().contains("W/\"tag-123\"");
        assertThat(response.isNotModified()).isFalse();
    }
}
