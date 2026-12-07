package org.acme.openapi.runtime.exceptions;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.acme.openapi.runtime.RateLimitInfo;
import org.acme.openapi.runtime.http.HttpResponse;

/**
 * Parses HTTP error responses into typed exceptions following Manifesto Section 4.1.
 *
 * <p>Converts structured API error responses into appropriate exception types:
 *
 * <ul>
 *   <li>400, 422 → {@link ValidationException}
 *   <li>401 → {@link AuthenticationException}
 *   <li>403 → {@link AuthorizationException}
 *   <li>404 → {@link NotFoundException}
 *   <li>429 → {@link RateLimitExceededException}
 *   <li>5xx → {@link ServerErrorException}
 *   <li>Other → {@link ApiException}
 * </ul>
 */
public class ErrorResponseParser {

    private final ObjectMapper objectMapper;

    /**
     * Creates an error response parser.
     *
     * @param objectMapper JSON object mapper for parsing error responses
     */
    public ErrorResponseParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Parses an HTTP error response into an appropriate exception.
     *
     * @param response the HTTP error response
     * @return typed exception based on status code
     */
    public ApiException parseErrorResponse(HttpResponse response) {
        ApiError error = parseApiError(response);
        int status = response.statusCode();

        return switch (status) {
            case 400, 422 -> new ValidationException(error);
            case 401 -> new AuthenticationException(error);
            case 403 -> new AuthorizationException(error);
            case 404 -> new NotFoundException(error);
            case 429 -> {
                RateLimitInfo rateLimitInfo = extractRateLimitInfo(response);
                yield new RateLimitExceededException(error, rateLimitInfo);
            }
            default -> {
                if (status >= 500) {
                    Integer retryAfter = extractRetryAfterSeconds(response);
                    yield new ServerErrorException(error, retryAfter);
                }
                yield new ApiException(error);
            }
        };
    }

    /**
     * Parses the response body into an ApiError.
     *
     * <p>Attempts to parse the standard error schema. If parsing fails, creates a basic error from
     * status code and response body.
     *
     * @param response the HTTP response
     * @return parsed or constructed ApiError
     */
    @SuppressWarnings("unchecked")
    private ApiError parseApiError(HttpResponse response) {
        try {
            byte[] body = response.body().orElse(new byte[0]);
            if (body.length == 0) {
                return createBasicError(response);
            }

            // Parse JSON response
            Map<String, Object> errorMap = objectMapper.readValue(body, Map.class);

            // Extract standard error fields
            int status = getInt(errorMap, "status", response.statusCode());
            String title = getString(errorMap, "title", "API Error");
            String detail = getString(errorMap, "detail", new String(body));
            String instance = getString(errorMap, "instance", null);

            // Parse field errors if present
            List<ApiError.FieldError> fieldErrors = parseFieldErrors(errorMap);

            return ApiError.of(status, title, detail, instance, fieldErrors);

        } catch (IOException e) {
            // Failed to parse error response, create basic error
            return createBasicError(response);
        }
    }

    /**
     * Creates a basic error when parsing fails.
     *
     * @param response the HTTP response
     * @return basic ApiError
     */
    private ApiError createBasicError(HttpResponse response) {
        int status = response.statusCode();
        String title = getStatusTitle(status);
        String detail =
                response.body()
                        .map(String::new)
                        .filter(s -> !s.isBlank())
                        .orElse("HTTP " + status + " error");

        return ApiError.of(status, title, detail);
    }

    /**
     * Parses field-level validation errors from error response.
     *
     * @param errorMap parsed error JSON
     * @return list of field errors
     */
    @SuppressWarnings("unchecked")
    private List<ApiError.FieldError> parseFieldErrors(Map<String, Object> errorMap) {
        Object errorsObj = errorMap.get("errors");
        if (!(errorsObj instanceof List)) {
            return List.of();
        }

        List<Object> errorsList = (List<Object>) errorsObj;
        return errorsList.stream()
                .filter(obj -> obj instanceof Map)
                .map(obj -> (Map<String, Object>) obj)
                .map(
                        fieldMap -> {
                            String field = getString(fieldMap, "field", "unknown");
                            String message = getString(fieldMap, "message", "Validation error");
                            String code = getString(fieldMap, "code", null);
                            return ApiError.FieldError.of(field, message, code);
                        })
                .toList();
    }

    /**
     * Extracts rate limit information from response headers.
     *
     * @param response the HTTP response
     * @return rate limit info, or null if not present
     */
    private RateLimitInfo extractRateLimitInfo(HttpResponse response) {
        Map<String, String> headerMap = convertHeaders(response.headers());
        return RateLimitInfo.fromHeaders(headerMap);
    }

    /**
     * Extracts Retry-After seconds from response headers.
     *
     * @param response the HTTP response
     * @return retry-after seconds, or null if not present
     */
    private Integer extractRetryAfterSeconds(HttpResponse response) {
        return response.getHeader("Retry-After").map(this::parseRetryAfter).orElse(null);
    }

    /**
     * Parses Retry-After header value (supports both seconds and HTTP-date).
     *
     * @param value the header value
     * @return seconds to wait, or null if cannot parse
     */
    private Integer parseRetryAfter(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            // Could be HTTP-date format, not implemented for MVP
            return null;
        }
    }

    /**
     * Converts multi-value headers to simple map.
     *
     * @param headers multi-value header map
     * @return simple header map (first value only)
     */
    private Map<String, String> convertHeaders(Map<String, List<String>> headers) {
        return headers.entrySet().stream()
                .filter(e -> !e.getValue().isEmpty())
                .collect(
                        java.util.HashMap::new,
                        (m, e) -> m.put(e.getKey(), e.getValue().get(0)),
                        java.util.HashMap::putAll);
    }

    /**
     * Gets string value from map with default.
     *
     * @param map the map
     * @param key the key
     * @param defaultValue default if not found
     * @return value or default
     */
    private String getString(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        return value != null ? value.toString() : defaultValue;
    }

    /**
     * Gets integer value from map with default.
     *
     * @param map the map
     * @param key the key
     * @param defaultValue default if not found
     * @return value or default
     */
    private int getInt(Map<String, Object> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        return defaultValue;
    }

    /**
     * Gets standard title for HTTP status code.
     *
     * @param status HTTP status code
     * @return standard title
     */
    private String getStatusTitle(int status) {
        return switch (status) {
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 422 -> "Unprocessable Entity";
            case 429 -> "Too Many Requests";
            case 500 -> "Internal Server Error";
            case 503 -> "Service Unavailable";
            default -> "HTTP Error " + status;
        };
    }
}
