package org.acme.openapi.runtime.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.acme.openapi.runtime.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ErrorResponseParserTest {

    private ErrorResponseParser parser;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        parser = new ErrorResponseParser(mapper);
    }

    @Test
    void shouldParseNotFound() {
        HttpResponse response =
                HttpResponse.of(
                        404,
                        Map.of(),
                        "{\"title\":\"Not Found\", \"detail\":\"Missing\"}".getBytes());

        ApiException ex = parser.parseErrorResponse(response);
        assertThat(ex).isInstanceOf(NotFoundException.class);
        assertThat(ex.getTitle()).isEqualTo("Not Found");
    }

    @Test
    void shouldParseValidationError() {
        HttpResponse response =
                HttpResponse.of(
                        422,
                        Map.of(),
                        "{\"title\":\"Invalid\", \"errors\":[{\"field\":\"f\",\"message\":\"m\"}]}"
                                .getBytes());

        ApiException ex = parser.parseErrorResponse(response);
        assertThat(ex).isInstanceOf(ValidationException.class);
        assertThat(ex.getFieldErrors()).hasSize(1);
    }

    @Test
    void shouldParseAuthenticationError() {
        HttpResponse response = HttpResponse.of(401, Map.of(), null);

        ApiException ex = parser.parseErrorResponse(response);
        assertThat(ex).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void shouldParseServerError() {
        HttpResponse response = HttpResponse.of(500, Map.of("Retry-After", List.of("30")), null);

        ApiException ex = parser.parseErrorResponse(response);
        assertThat(ex).isInstanceOf(ServerErrorException.class);
    }

    @Test
    void shouldHandleMalformedJson() {
        HttpResponse response = HttpResponse.of(400, Map.of(), "invalid json".getBytes());

        ApiException ex = parser.parseErrorResponse(response);
        assertThat(ex).isInstanceOf(ValidationException.class);
        assertThat(ex.getDetail()).contains("invalid json");
    }
}
