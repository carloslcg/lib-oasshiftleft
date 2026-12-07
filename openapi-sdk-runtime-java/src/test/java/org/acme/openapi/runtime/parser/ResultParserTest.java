package org.acme.openapi.runtime.parser;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.acme.openapi.runtime.http.HttpResponse;
import org.acme.openapi.runtime.result.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResultParserTest {

    private ResultParser parser;
    private ObjectMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new ObjectMapper();
        parser = new ResultParser(mapper);
    }

    @Test
    void shouldParseSuccess() {
        HttpResponse response = HttpResponse.of(200, Map.of(), "{\"name\":\"test\"}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getValue().name()).isEqualTo("test");
    }

    @Test
    void shouldParseSuccessWithNoBody() {
        HttpResponse response = HttpResponse.of(200, Map.of(), null);

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result.isError()).isTrue();
        assertThat(result).isInstanceOf(ClientError.class);
    }

    @Test
    void shouldParseVoidSuccess() {
        HttpResponse response = HttpResponse.withoutBody(204, Map.of());

        Result<Void> result = parser.parseVoid(response);
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void shouldParseMalformedJson() {
        HttpResponse response = HttpResponse.of(200, Map.of(), "not json".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result.isError()).isTrue();
        assertThat(result).isInstanceOf(ClientError.class);
    }

    @Test
    void shouldParseNotFound() {
        HttpResponse response =
                HttpResponse.of(
                        404,
                        Map.of(),
                        "{\"title\":\"Not Found\", \"detail\":\"User 123 not found\"}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(NotFound.class);
        assertThat(((NotFound) (Object) result).detail()).isEqualTo("User 123 not found");
    }

    @Test
    void shouldParseValidationError() {
        HttpResponse response =
                HttpResponse.of(
                        400,
                        Map.of(),
                        "{\"title\":\"Validation Failed\", \"errors\":[{\"field\":\"email\", \"message\":\"invalid\"}]}"
                                .getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(ValidationError.class);
        assertThat(((ValidationError) (Object) result).fieldErrors()).hasSize(1);
    }

    @Test
    void shouldParseAuthenticationError() {
        HttpResponse response =
                HttpResponse.of(401, Map.of(), "{\"title\":\"Auth Error\"}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(AuthenticationError.class);
        assertThat(((AuthenticationError) (Object) result).toException())
                .isInstanceOf(org.acme.openapi.runtime.exceptions.AuthenticationException.class);
    }

    @Test
    void shouldParseAuthorizationError() {
        HttpResponse response =
                HttpResponse.of(403, Map.of(), "{\"title\":\"Auth Error\"}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(AuthorizationError.class);
        assertThat(((AuthorizationError) (Object) result).toException())
                .isInstanceOf(org.acme.openapi.runtime.exceptions.AuthorizationException.class);
    }

    @Test
    void shouldParseRateLimitExceeded() {
        HttpResponse response =
                HttpResponse.of(
                        429,
                        Map.of("X-RateLimit-Limit", java.util.List.of("100")),
                        "{\"title\":\"Too Many\"}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(RateLimitExceeded.class);
        assertThat(((RateLimitExceeded) (Object) result).toException())
                .isInstanceOf(org.acme.openapi.runtime.exceptions.RateLimitExceededException.class);
    }

    @Test
    void shouldHandleMissingFieldsInError() {
        HttpResponse response = HttpResponse.of(404, Map.of(), "{}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(NotFound.class);
        assertThat(((NotFound) (Object) result).title()).contains("Not Found");
        assertThat(((NotFound) (Object) result).toException())
                .isInstanceOf(org.acme.openapi.runtime.exceptions.NotFoundException.class);
    }

    @Test
    void shouldParseServerError() {
        HttpResponse response =
                HttpResponse.of(500, Map.of(), "{\"title\":\"Internal Error\"}".getBytes());

        Result<TestModel> result = parser.parse(response, TestModel.class);
        assertThat(result).isInstanceOf(ServerError.class);
    }

    private record TestModel(String name) {}
}
