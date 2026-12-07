package org.acme.openapi.runtime.parser;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import java.util.stream.StreamSupport;
import org.acme.openapi.runtime.RateLimitInfo;
import org.acme.openapi.runtime.http.HttpResponse;
import org.acme.openapi.runtime.result.*;

/**
 * Parses HTTP responses into Result types following Railway-Oriented Programming.
 *
 * <p>Converts HTTP responses to either Success or appropriate error types based on status codes.
 * Supports RFC 7807 Problem Details JSON format for error responses.
 *
 * <p>Example usage:
 *
 * <pre>{@code
 * ResultParser parser = new ResultParser(objectMapper);
 * Result<User> result = parser.parse(httpResponse, User.class);
 *
 * return switch (result) {
 *   case Success(var user) -> processUser(user);
 *   case ValidationError(var errors) -> handleValidation(errors);
 *   case NotFound(var detail) -> handleNotFound(detail);
 *   // ... handle other error cases
 * };
 * }</pre>
 */
public final class ResultParser {
    private final ObjectMapper objectMapper;

    /**
     * Creates a parser with the given ObjectMapper.
     *
     * @param objectMapper JSON mapper for serialization
     */
    public ResultParser(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper cannot be null");
    }

    /**
     * Parses HTTP response into Result type.
     *
     * @param response HTTP response to parse
     * @param type expected success type
     * @param <T> success value type
     * @return Result containing either success value or error
     */
    public <T> Result<T> parse(HttpResponse response, Class<T> type) {
        Objects.requireNonNull(response, "response cannot be null");
        Objects.requireNonNull(type, "type cannot be null");

        if (isSuccessful(response.statusCode())) {
            return parseSuccess(response, type);
        } else {
            return parseError(response);
        }
    }

    /**
     * Parses HTTP response into Result type with generic type support.
     *
     * <p>Use this method for parameterized types like List&lt;T&gt;, Map&lt;K,V&gt;, etc.
     *
     * <p>Example:
     *
     * <pre>{@code
     * Result<List<Pet>> result = parser.parse(response, new TypeReference<List<Pet>>() {});
     * }</pre>
     *
     * @param response HTTP response to parse
     * @param typeRef type reference for generic types
     * @param <T> success value type
     * @return Result containing either success value or error
     */
    public <T> Result<T> parse(HttpResponse response, TypeReference<T> typeRef) {
        Objects.requireNonNull(response, "response cannot be null");
        Objects.requireNonNull(typeRef, "typeRef cannot be null");

        if (isSuccessful(response.statusCode())) {
            return parseSuccessWithTypeRef(response, typeRef);
        } else {
            return parseError(response);
        }
    }

    /**
     * Parses HTTP response into Result type with no expected body (e.g., DELETE operations).
     *
     * @param response HTTP response to parse
     * @return Result containing Void or error
     */
    public Result<Void> parseVoid(HttpResponse response) {
        Objects.requireNonNull(response, "response cannot be null");

        if (isSuccessful(response.statusCode())) {
            return new Success<>(null);
        } else {
            return parseError(response);
        }
    }

    private boolean isSuccessful(int statusCode) {
        return statusCode >= 200 && statusCode < 300;
    }

    private <T> Result<T> parseSuccess(HttpResponse response, Class<T> type) {
        try {
            var body = response.body();
            if (body.isEmpty() || body.get().length == 0) {
                // Handle empty successful responses (e.g., 204 No Content)
                if (type == Void.class) {
                    @SuppressWarnings("unchecked")
                    Result<T> voidResult = (Result<T>) new Success<>(null);
                    return voidResult;
                }
                // Empty body for non-void type is unexpected
                return parseClientError(
                        400,
                        "Empty Response",
                        "Expected response body but received empty content",
                        null);
            }

            var value = objectMapper.readValue(body.get(), type);
            return new Success<>(value);
        } catch (Exception e) {
            // JSON parsing failed - return as client error
            return parseClientError(
                    400,
                    "Response Parse Error",
                    "Failed to parse response body: " + e.getMessage(),
                    null);
        }
    }

    private <T> Result<T> parseSuccessWithTypeRef(HttpResponse response, TypeReference<T> typeRef) {
        try {
            var body = response.body();
            if (body.isEmpty() || body.get().length == 0) {
                // Empty body for parameterized types is unexpected
                return parseClientError(
                        400,
                        "Empty Response",
                        "Expected response body but received empty content",
                        null);
            }

            var value = objectMapper.readValue(body.get(), typeRef);
            return new Success<>(value);
        } catch (Exception e) {
            // JSON parsing failed - return as client error
            return parseClientError(
                    400,
                    "Response Parse Error",
                    "Failed to parse response body: " + e.getMessage(),
                    null);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> Result<T> parseError(HttpResponse response) {
        var status = response.statusCode();

        return (Result<T>)
                switch (status) {
                    case 400, 422 -> parseValidationError(response);
                    case 401 -> parseAuthenticationError(response);
                    case 403 -> parseAuthorizationError(response);
                    case 404 -> parseNotFound(response);
                    case 429 -> parseRateLimitExceeded(response);
                    default -> {
                        if (status >= 500) {
                            yield parseServerError(response);
                        } else if (status >= 400) {
                            yield parseGenericClientError(response);
                        } else {
                            // Unexpected status code
                            yield parseClientError(
                                    status,
                                    "Unexpected Status",
                                    "Received unexpected HTTP status: " + status,
                                    null);
                        }
                    }
                };
    }

    private ValidationError parseValidationError(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Validation Error");
        var detail = extractString(errorJson, "detail", "Request validation failed");
        var instance = extractOptionalString(errorJson, "instance");
        var fieldErrors = extractFieldErrors(errorJson);

        return ValidationError.of(
                response.statusCode(), title, detail, instance.orElse(null), fieldErrors);
    }

    private List<ValidationError.FieldError> extractFieldErrors(JsonNode errorJson) {
        if (!errorJson.has("errors") || !errorJson.get("errors").isArray()) {
            return List.of();
        }

        return StreamSupport.stream(errorJson.get("errors").spliterator(), false)
                .filter(JsonNode::isObject)
                .map(this::parseFieldError)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
    }

    private Optional<ValidationError.FieldError> parseFieldError(JsonNode node) {
        if (!node.has("field") || !node.has("message")) {
            return Optional.empty();
        }

        var field = node.get("field").asText();
        var message = node.get("message").asText();
        var code = extractOptionalString(node, "code").orElse(null);

        return Optional.of(ValidationError.FieldError.of(field, message, code));
    }

    private AuthenticationError parseAuthenticationError(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Authentication Required");
        var detail =
                extractString(errorJson, "detail", "Authentication credentials missing or invalid");
        var instance = extractOptionalString(errorJson, "instance");

        return AuthenticationError.of(title, detail, instance.orElse(null));
    }

    private AuthorizationError parseAuthorizationError(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Access Forbidden");
        var detail =
                extractString(errorJson, "detail", "Insufficient permissions for this operation");
        var instance = extractOptionalString(errorJson, "instance");

        return AuthorizationError.of(title, detail, instance.orElse(null));
    }

    private NotFound parseNotFound(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Resource Not Found");
        var detail = extractString(errorJson, "detail", "The requested resource does not exist");
        var instance = extractOptionalString(errorJson, "instance");

        return NotFound.of(title, detail, instance.orElse(null));
    }

    private RateLimitExceeded parseRateLimitExceeded(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Rate Limit Exceeded");
        var detail = extractString(errorJson, "detail", "Too many requests");
        var instance = extractOptionalString(errorJson, "instance").orElse(null);

        var rateLimitInfo = extractRateLimitInfo(response);

        return RateLimitExceeded.of(title, detail, instance, rateLimitInfo);
    }

    private RateLimitInfo extractRateLimitInfo(HttpResponse response) {
        var limit = response.getHeader("X-RateLimit-Limit").map(Integer::parseInt);
        var remaining = response.getHeader("X-RateLimit-Remaining").map(Integer::parseInt);
        var resetTime =
                response.getHeader("X-RateLimit-Reset")
                        .map(Long::parseLong)
                        .map(Instant::ofEpochSecond);
        var retryAfter = response.getHeader("Retry-After").map(Integer::parseInt);

        return new RateLimitInfo(limit, remaining, resetTime, retryAfter);
    }

    private ServerError parseServerError(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Internal Server Error");
        var detail = extractString(errorJson, "detail", "An unexpected server error occurred");
        var instance = extractOptionalString(errorJson, "instance").orElse(null);
        var retryAfter = response.getHeader("Retry-After").map(Integer::parseInt).orElse(null);

        return ServerError.of(response.statusCode(), title, detail, instance, retryAfter);
    }

    private ClientError parseGenericClientError(HttpResponse response) {
        var errorJson = parseErrorBody(response);

        var title = extractString(errorJson, "title", "Client Error");
        var detail = extractString(errorJson, "detail", "Request could not be processed");
        var instance = extractOptionalString(errorJson, "instance");

        return ClientError.of(response.statusCode(), title, detail, instance.orElse(null));
    }

    private <T> Result<T> parseClientError(
            int statusCode, String title, String detail, String instance) {
        @SuppressWarnings("unchecked")
        var error = (Result<T>) ClientError.of(statusCode, title, detail, instance);
        return error;
    }

    private JsonNode parseErrorBody(HttpResponse response) {
        try {
            var body = response.body();
            if (body.isEmpty() || body.get().length == 0) {
                return objectMapper.createObjectNode();
            }
            return objectMapper.readTree(body.get());
        } catch (Exception e) {
            // Return empty JSON if parsing fails
            return objectMapper.createObjectNode();
        }
    }

    private String extractString(JsonNode node, String field, String defaultValue) {
        if (node.has(field) && node.get(field).isTextual()) {
            return node.get(field).asText();
        }
        return defaultValue;
    }

    private Optional<String> extractOptionalString(JsonNode node, String field) {
        if (node.has(field) && node.get(field).isTextual()) {
            return Optional.of(node.get(field).asText());
        }
        return Optional.empty();
    }
}
