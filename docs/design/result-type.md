# Sealed Result Type Design for SDK Error Handling

**Created**: 2025-11-24
**Status**: ✅ Implemented
**Related**: [`OPENAPI-STANDARDS-MANIFESTO.md`](../../OPENAPI-STANDARDS-MANIFESTO.md), [`docs/design/sdk-generator.md`](sdk-generator.md), [`openapi-sdk-runtime-java/README.md`](../../openapi-sdk-runtime-java/README.md)

> **As-Built Note**: This design has been implemented in `openapi-sdk-runtime-java` (`org.acme.openapi.runtime.result.*` and `ResultParser`) and integrated into `openapi-sdk-generator-core` (`api.mustache`). The original planning checklists and timelines below are preserved for historical context.

---

## Table of Contents

1. [Problem Statement](#problem-statement)
2. [Design Philosophy](#design-philosophy)
3. [Sealed Interface Architecture](#sealed-interface-architecture)
4. [Result Type Patterns](#result-type-patterns)
5. [Migration Strategy](#migration-strategy)
6. [Code Examples](#code-examples)
7. [Trade-offs Analysis](#trade-offs-analysis)
8. [Implementation Plan](#implementation-plan)
9. [Open Questions](#open-questions)

---

## Problem Statement

### Current State (Exception-Based)

We just implemented exception-based error handling following RFC 7807 Problem Details:

```java
try {
  User user = usersApi.createUser(newUser);
  // Success path
} catch (ValidationException e) {
  // Handle validation errors
} catch (RateLimitExceededException e) {
  // Handle rate limiting
} catch (ApiException e) {
  // Handle other errors
}
```

**Issues with Exception-Based Approach:**

1. **Not Type-Safe**: Compiler doesn't enforce error handling
2. **Hidden Control Flow**: Exceptions are invisible in method signatures
3. **Performance Overhead**: Exception creation and stack traces are expensive
4. **Not Functional**: Doesn't compose well with functional programming patterns
5. **Forces Try-Catch**: Verbose error handling with nested try-catch blocks

### Desired State (Sealed Result Types)

```java
Result<User> result = usersApi.createUser(newUser);

// Pattern matching (Java 25 — exhaustive across all 8 sealed variants)
String message = switch (result) {
  case Success(var user) -> "Created user: " + user.email();
  case ValidationError err -> "Validation failed: " + err.fieldErrors();
  case AuthenticationError err -> "Unauthorized: " + err.detail();
  case AuthorizationError err -> "Forbidden: " + err.detail();
  case NotFound err -> "Not found: " + err.detail();
  case RateLimitExceeded err -> "Rate limited. Retry after: " + err.calculateWaitTime();
  case ServerError err -> "Server error: " + err.detail();
  case ClientError err -> "Client error: " + err.detail();
};

// Or imperative style
if (result.isSuccess()) {
  User user = result.getValue();
  // Success path
} else if (result.isValidationError()) {
  ValidationError error = (ValidationError) result;
  // Handle validation
}

// Or functional style
result
  .map(user -> processUser(user))
  .mapError(error -> logError(error))
  .orElseThrow();
```

---

## Design Philosophy

### Core Principles

1. **Type Safety**: Compiler enforces exhaustive error handling via sealed types
2. **Explicit Control Flow**: Errors are visible in method signatures
3. **Railway-Oriented Programming**: Success/failure paths clearly separated
4. **Pattern Matching**: Leverage Java 25 pattern matching for elegant error handling
5. **Zero-Cost Abstractions**: No stack traces unless explicitly needed
6. **Functional Composition**: Supports map, flatMap, filter, fold operations

### Manifesto Alignment

The manifesto emphasizes:
- **Predictability**: Clear, type-safe error handling
- **Developer Experience**: Intuitive, compiler-checked error handling
- **Performance**: Avoid exception overhead in normal control flow
- **Testability**: Errors are values, easy to test without mocking

---

## Sealed Interface Architecture

### Base Result Type

```java
/**
 * Sealed result type for API operations following Railway-Oriented Programming.
 *
 * <p>Represents either successful response or typed error following Manifesto Section 4.1.
 *
 * @param <T> the type of successful result data
 */
public sealed interface Result<T>
    permits Success, ValidationError, AuthenticationError, AuthorizationError,
            NotFound, RateLimitExceeded, ServerError, ClientError {

    /**
     * Checks if this result is successful.
     *
     * @return true if Success
     */
    boolean isSuccess();

    /**
     * Checks if this result is an error.
     *
     * @return true if any error type
     */
    default boolean isError() {
        return !isSuccess();
    }

    /**
     * Gets the success value if present.
     *
     * @return success value
     * @throws IllegalStateException if result is an error
     */
    T getValue();

    /**
     * Gets the error if present.
     *
     * @return error result
     * @throws IllegalStateException if result is successful
     */
    ErrorResult getError();

    /**
     * Transforms the success value if present.
     *
     * @param mapper transformation function
     * @param <U> new value type
     * @return new Result with transformed value
     */
    <U> Result<U> map(java.util.function.Function<T, U> mapper);

    /**
     * Transforms the success value with function that returns Result.
     *
     * @param mapper transformation function
     * @param <U> new value type
     * @return flattened Result
     */
    <U> Result<U> flatMap(java.util.function.Function<T, Result<U>> mapper);

    /**
     * Transforms the error if present.
     *
     * @param mapper error transformation function
     * @return new Result with transformed error
     */
    Result<T> mapError(java.util.function.Function<ErrorResult, ErrorResult> mapper);

    /**
     * Gets the value or returns default.
     *
     * @param defaultValue default value if error
     * @return value or default
     */
    T orElse(T defaultValue);

    /**
     * Gets the value or computes default.
     *
     * @param supplier default value supplier
     * @return value or computed default
     */
    T orElseGet(java.util.function.Supplier<T> supplier);

    /**
     * Gets the value or throws exception.
     *
     * @return value
     * @throws ApiException if result is an error
     */
    T orElseThrow();

    /**
     * Gets the value or throws custom exception.
     *
     * @param exceptionSupplier exception supplier
     * @param <X> exception type
     * @return value
     * @throws X if result is an error
     */
    <X extends Throwable> T orElseThrow(java.util.function.Supplier<X> exceptionSupplier) throws X;

    /**
     * Executes action if successful.
     *
     * @param action action to execute
     * @return this result for chaining
     */
    Result<T> onSuccess(java.util.function.Consumer<T> action);

    /**
     * Executes action if error.
     *
     * @param action action to execute
     * @return this result for chaining
     */
    Result<T> onError(java.util.function.Consumer<ErrorResult> action);

    /**
     * Folds the result into a single value.
     *
     * @param successMapper success transformation
     * @param errorMapper error transformation
     * @param <U> result type
     * @return folded value
     */
    <U> U fold(
        java.util.function.Function<T, U> successMapper,
        java.util.function.Function<ErrorResult, U> errorMapper
    );
}
```

### Success Type

```java
/**
 * Successful API result.
 *
 * @param <T> the type of result data
 * @param value the successful result value
 */
public record Success<T>(T value) implements Result<T> {

    @Override
    public boolean isSuccess() {
        return true;
    }

    @Override
    public T getValue() {
        return value;
    }

    @Override
    public ErrorResult getError() {
        throw new IllegalStateException("Success result has no error");
    }

    @Override
    public <U> Result<U> map(java.util.function.Function<T, U> mapper) {
        return new Success<>(mapper.apply(value));
    }

    @Override
    public <U> Result<U> flatMap(java.util.function.Function<T, Result<U>> mapper) {
        return mapper.apply(value);
    }

    @Override
    public Result<T> mapError(java.util.function.Function<ErrorResult, ErrorResult> mapper) {
        return this; // No error to map
    }

    @Override
    public T orElse(T defaultValue) {
        return value;
    }

    @Override
    public T orElseGet(java.util.function.Supplier<T> supplier) {
        return value;
    }

    @Override
    public T orElseThrow() {
        return value;
    }

    @Override
    public <X extends Throwable> T orElseThrow(java.util.function.Supplier<X> exceptionSupplier) {
        return value;
    }

    @Override
    public Result<T> onSuccess(java.util.function.Consumer<T> action) {
        action.accept(value);
        return this;
    }

    @Override
    public Result<T> onError(java.util.function.Consumer<ErrorResult> action) {
        return this; // No error to handle
    }

    @Override
    public <U> U fold(
            java.util.function.Function<T, U> successMapper,
            java.util.function.Function<ErrorResult, U> errorMapper) {
        return successMapper.apply(value);
    }
}
```

### Error Base Type

```java
/**
 * Base sealed interface for all error results.
 *
 * <p>All error types implement this for common error handling operations.
 */
public sealed interface ErrorResult
    permits ValidationError, AuthenticationError, AuthorizationError,
            NotFound, RateLimitExceeded, ServerError, ClientError {

    /**
     * Gets the HTTP status code.
     *
     * @return status code
     */
    int statusCode();

    /**
     * Gets the error title.
     *
     * @return error title
     */
    String title();

    /**
     * Gets the detailed error message.
     *
     * @return error detail
     */
    String detail();

    /**
     * Gets the error instance URI.
     *
     * @return instance URI if present
     */
    java.util.Optional<String> instance();

    /**
     * Converts this error to an exception for interop.
     *
     * @return API exception
     */
    ApiException toException();
}
```

### Specific Error Types

```java
/**
 * Validation error with field-level details (400, 422).
 *
 * @param statusCode HTTP status code
 * @param title error title
 * @param detail error detail
 * @param instance error instance URI
 * @param fieldErrors list of field-level validation errors
 */
public record ValidationError(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance,
        java.util.List<FieldError> fieldErrors)
    implements ErrorResult, Result<Object> {

    @Override
    public boolean isSuccess() {
        return false;
    }

    @Override
    public Object getValue() {
        throw new IllegalStateException("Error result has no value");
    }

    @Override
    public ErrorResult getError() {
        return this;
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail,
            instance.orElse(null), fieldErrors);
        return new ValidationException(apiError);
    }

    public boolean hasFieldErrors() {
        return fieldErrors != null && !fieldErrors.isEmpty();
    }

    /**
     * Field-level validation error.
     */
    public record FieldError(
        String field,
        String message,
        java.util.Optional<String> code
    ) {}

    // Implement Result interface methods delegating to error behavior...
}

/**
 * Authentication error (401).
 */
public record AuthenticationError(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance)
    implements ErrorResult, Result<Object> {

    public AuthenticationError {
        if (statusCode != 401) {
            throw new IllegalArgumentException("Authentication error must have status 401");
        }
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new AuthenticationException(apiError);
    }

    // Implement Result interface methods...
}

/**
 * Authorization error (403).
 */
public record AuthorizationError(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance)
    implements ErrorResult, Result<Object> {

    public AuthorizationError {
        if (statusCode != 403) {
            throw new IllegalArgumentException("Authorization error must have status 403");
        }
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new AuthorizationException(apiError);
    }

    // Implement Result interface methods...
}

/**
 * Not found error (404).
 */
public record NotFound(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance)
    implements ErrorResult, Result<Object> {

    public NotFound {
        if (statusCode != 404) {
            throw new IllegalArgumentException("Not found error must have status 404");
        }
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new NotFoundException(apiError);
    }

    // Implement Result interface methods...
}

/**
 * Rate limit exceeded error (429) with retry timing.
 */
public record RateLimitExceeded(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance,
        RateLimitInfo rateLimitInfo)
    implements ErrorResult, Result<Object> {

    public RateLimitExceeded {
        if (statusCode != 429) {
            throw new IllegalArgumentException("Rate limit error must have status 429");
        }
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new RateLimitExceededException(apiError, rateLimitInfo);
    }

    /**
     * Gets the retry-after duration.
     */
    public java.util.Optional<java.time.Duration> retryAfter() {
        return rateLimitInfo.retryAfter().map(java.time.Duration::ofSeconds);
    }

    /**
     * Gets the reset time.
     */
    public java.util.Optional<java.time.Instant> resetTime() {
        return rateLimitInfo.resetTime();
    }

    /**
     * Calculates optimal wait time before retry.
     */
    public java.util.Optional<java.time.Duration> calculateWaitTime() {
        return retryAfter()
            .or(() -> resetTime()
                .map(reset -> java.time.Duration.between(java.time.Instant.now(), reset))
                .filter(d -> d.isPositive()));
    }

    // Implement Result interface methods...
}

/**
 * Server error (5xx) with optional retry timing.
 */
public record ServerError(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance,
        java.util.Optional<Integer> retryAfterSeconds)
    implements ErrorResult, Result<Object> {

    public ServerError {
        if (statusCode < 500 || statusCode >= 600) {
            throw new IllegalArgumentException("Server error must have 5xx status code");
        }
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new ServerErrorException(apiError, retryAfterSeconds.orElse(null));
    }

    public boolean isServiceUnavailable() {
        return statusCode == 503;
    }

    public java.util.Optional<java.time.Duration> retryAfter() {
        return retryAfterSeconds.map(java.time.Duration::ofSeconds);
    }

    // Implement Result interface methods...
}

/**
 * Generic client error (4xx) not covered by specific types.
 */
public record ClientError(
        int statusCode,
        String title,
        String detail,
        java.util.Optional<String> instance)
    implements ErrorResult, Result<Object> {

    public ClientError {
        if (statusCode < 400 || statusCode >= 500) {
            throw new IllegalArgumentException("Client error must have 4xx status code");
        }
    }

    @Override
    public ApiException toException() {
        ApiError apiError = ApiError.of(statusCode, title, detail, instance.orElse(null));
        return new ApiException(apiError);
    }

    // Implement Result interface methods...
}
```

---

## Result Type Patterns

### Pattern 1: Pattern Matching (Recommended)

```java
Result<User> result = usersApi.createUser(newUser);

return switch (result) {
    case Success(var user) -> {
        logger.info("Created user: {}", user.id());
        yield ResponseEntity.ok(user);
    }
    case ValidationError(var status, var title, var detail, var instance, var errors) -> {
        logger.warn("Validation failed: {}", errors);
        yield ResponseEntity.badRequest().body(errors);
    }
    case RateLimitExceeded(var status, var title, var detail, var instance, var info) -> {
        var waitTime = info.calculateWaitTime().orElse(Duration.ofSeconds(60));
        logger.warn("Rate limited. Retry after {}s", waitTime.getSeconds());
        yield ResponseEntity.status(429)
            .header("Retry-After", String.valueOf(waitTime.getSeconds()))
            .build();
    }
    case AuthenticationError(var status, var title, var detail, var instance) -> {
        logger.warn("Authentication failed: {}", detail);
        yield ResponseEntity.status(401).build();
    }
    case NotFound(var status, var title, var detail, var instance) -> {
        logger.info("User not found: {}", detail);
        yield ResponseEntity.notFound().build();
    }
    case ServerError(var status, var title, var detail, var instance, var retryAfter) -> {
        logger.error("Server error: {}", detail);
        yield ResponseEntity.status(500).body(detail);
    }
    // Compiler enforces exhaustiveness!
};
```

### Pattern 2: Functional Composition

```java
Result<User> result = usersApi.createUser(newUser);

// Transform success value
Result<UserDto> dtoResult = result.map(user -> toDto(user));

// Chain operations
Result<Order> orderResult = result
    .flatMap(user -> ordersApi.createOrder(user.id(), order))
    .map(order -> enrichOrder(order));

// Handle errors functionally
result
    .onSuccess(user -> logger.info("Created: {}", user.id()))
    .onError(error -> logger.error("Failed: {}", error.detail()));

// Fold into single value
String message = result.fold(
    user -> "Success: " + user.email(),
    error -> "Error: " + error.detail()
);
```

### Pattern 3: Imperative Style

```java
Result<User> result = usersApi.createUser(newUser);

if (result.isSuccess()) {
    User user = result.getValue();
    // Handle success
} else {
    ErrorResult error = result.getError();

    if (error instanceof ValidationError validationError) {
        // Handle validation errors
        for (var fieldError : validationError.fieldErrors()) {
            System.err.println(fieldError.field() + ": " + fieldError.message());
        }
    } else if (error instanceof RateLimitExceeded rateLimitError) {
        // Handle rate limiting
        Duration waitTime = rateLimitError.calculateWaitTime().orElse(Duration.ofMinutes(1));
        Thread.sleep(waitTime.toMillis());
        // Retry...
    }
}
```

### Pattern 4: Backwards Compatibility (Exception Bridge)

```java
Result<User> result = usersApi.createUser(newUser);

// Convert to exception for legacy code
try {
    User user = result.orElseThrow();
    // Success path
} catch (ValidationException e) {
    // Handle as before
} catch (ApiException e) {
    // Handle as before
}
```

---

## Migration Strategy

### Phase 1: Implement Result Types (Week 1)

**Tasks:**
1. Create `Result<T>` sealed interface hierarchy
2. Implement `Success<T>` record
3. Implement error record types (ValidationError, NotFound, etc.)
4. Add functional methods (map, flatMap, fold, etc.)
5. Unit test all result types

**Deliverables:**
- `org.acme.openapi.runtime.result` package with all types
- Comprehensive unit tests
- Documentation examples

### Phase 2: Update ErrorResponseParser (Week 1)

**Tasks:**
1. Modify `ErrorResponseParser` to return `Result<T>` instead of throwing
2. Parse HTTP responses into sealed error types
3. Preserve exception-based parser for backwards compatibility (deprecated)
4. Integration tests

**Deliverables:**
- `ResultParser` class parsing responses to `Result<T>`
- Deprecated `ErrorResponseParser` for migration period
- Integration tests

### Phase 3: Update Templates (Week 2)

**Tasks:**
1. Modify `apiClient.mustache` to return `Result<T>` from operations
2. Update method signatures: `public Result<User> createUser(User user)`
3. Generate both result-based and exception-based methods (overloads)
4. Update JavaDoc examples

**Template Changes:**
```mustache
/**
 * {{summary}}
 * {{notes}}
 {{#allParams}}
 * @param {{paramName}} {{description}}
 {{/allParams}}
 * @return Result containing {{returnType}} or error
 */
public Result<{{returnType}}> {{operationId}}({{#allParams}}{{{dataType}}} {{paramName}}{{^-last}}, {{/-last}}{{/allParams}}) {
    // Build request...
    HttpResponse response = apiClient.execute(...);

    // Parse response into Result
    return ResultParser.parse(response, {{returnType}}.class);
}

/**
 * @deprecated Use {@link #{{operationId}}} returning Result instead
 */
@Deprecated(since = "2.0", forRemoval = true)
public {{returnType}} {{operationId}}Unsafe({{#allParams}}{{{dataType}}} {{paramName}}{{^-last}}, {{/-last}}{{/allParams}})
    throws IOException, InterruptedException {
    return {{operationId}}({{#allParams}}{{paramName}}{{^-last}}, {{/-last}}{{/allParams}})
        .orElseThrow();
}
```

### Phase 4: Update Tests & Documentation (Week 2)

**Tasks:**
1. Update `ManifestoComplianceIT` to test result-based error handling
2. Add pattern matching examples to docs
3. Update README with migration guide
4. Create example projects demonstrating patterns

### Phase 5: Deprecation & Removal (Future)

**Timeline:**
- v2.0: Introduce result types, mark exceptions as deprecated
- v3.0: Remove exception-based methods

---

## Code Examples

### Example 1: Spring Boot Controller

```java
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UsersApi usersApi;

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest request) {
        User newUser = new User(request.email(), request.firstName(), request.lastName());
        Result<User> result = usersApi.createUser(newUser);

        return switch (result) {
            case Success(var user) ->
                ResponseEntity.status(201)
                    .header("Location", "/api/users/" + user.id())
                    .body(user);

            case ValidationError(var status, var title, var detail, var instance, var errors) ->
                ResponseEntity.badRequest().body(Map.of(
                    "title", title,
                    "errors", errors.stream()
                        .map(e -> Map.of("field", e.field(), "message", e.message()))
                        .toList()
                ));

            case RateLimitExceeded(var status, var title, var detail, var instance, var info) -> {
                var waitTime = info.calculateWaitTime().orElse(Duration.ofSeconds(60));
                yield ResponseEntity.status(429)
                    .header("Retry-After", String.valueOf(waitTime.getSeconds()))
                    .body(Map.of("message", detail, "retryAfter", waitTime.getSeconds()));
            }

            case AuthenticationError(var status, var title, var detail, var instance) ->
                ResponseEntity.status(401).body(Map.of("message", detail));

            case AuthorizationError(var status, var title, var detail, var instance) ->
                ResponseEntity.status(403).body(Map.of("message", detail));

            case NotFound(var status, var title, var detail, var instance) ->
                ResponseEntity.notFound().build();

            case ServerError(var status, var title, var detail, var instance, var retryAfter) ->
                ResponseEntity.status(500).body(Map.of("message", detail));

            case ClientError(var status, var title, var detail, var instance) ->
                ResponseEntity.status(status).body(Map.of("message", detail));
        };
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUser(@PathVariable String id) {
        return usersApi.getUser(id)
            .map(user -> ResponseEntity.ok(user))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
```

### Example 2: Retry Logic with Rate Limiting

```java
public class ResilientApiClient {

    private final UsersApi usersApi;
    private final int maxRetries = 3;

    public User createUserWithRetry(User newUser) {
        int attempt = 0;

        while (attempt < maxRetries) {
            Result<User> result = usersApi.createUser(newUser);

            switch (result) {
                case Success(var user) -> {
                    return user;
                }
                case RateLimitExceeded(var status, var title, var detail, var instance, var info) -> {
                    Duration waitTime = info.calculateWaitTime()
                        .orElse(Duration.ofSeconds(60));

                    logger.warn("Rate limited on attempt {}. Waiting {}s",
                        attempt + 1, waitTime.getSeconds());

                    Thread.sleep(waitTime.toMillis());
                    attempt++;
                    continue;
                }
                case ServerError(var status, var title, var detail, var instance, var retryAfter) -> {
                    if (attempt < maxRetries - 1) {
                        Duration waitTime = retryAfter
                            .map(Duration::ofSeconds)
                            .orElse(Duration.ofSeconds(5 * (attempt + 1)));

                        logger.warn("Server error on attempt {}. Retrying in {}s",
                            attempt + 1, waitTime.getSeconds());

                        Thread.sleep(waitTime.toMillis());
                        attempt++;
                        continue;
                    }
                    throw result.toException();
                }
                default -> throw result.getError().toException();
            }
        }

        throw new RuntimeException("Max retries exceeded");
    }
}
```

### Example 3: Functional Pipeline

```java
public class UserService {

    private final UsersApi usersApi;
    private final EmailService emailService;

    public Result<String> createUserAndSendWelcomeEmail(CreateUserRequest request) {
        User newUser = new User(request.email(), request.firstName(), request.lastName());

        return usersApi.createUser(newUser)
            .flatMap(user ->
                emailService.sendWelcomeEmail(user.email())
                    .map(emailId -> user.id())
            )
            .onSuccess(userId -> logger.info("User created and welcomed: {}", userId))
            .onError(error -> logger.error("Failed to create user: {}", error.detail()));
    }

    public List<User> getAllUsersOrEmpty() {
        return usersApi.listUsers()
            .orElse(List.of());
    }

    public String getUserDisplayName(String userId) {
        return usersApi.getUser(userId)
            .map(user -> user.firstName() + " " + user.lastName())
            .orElse("Unknown User");
    }
}
```

### Example 4: Validation Error Handling

```java
public class UserValidator {

    public void validateAndCreate(CreateUserRequest request) {
        Result<User> result = usersApi.createUser(
            new User(request.email(), request.firstName(), request.lastName())
        );

        if (result instanceof ValidationError validationError) {
            Map<String, String> fieldErrors = validationError.fieldErrors().stream()
                .collect(Collectors.toMap(
                    FieldError::field,
                    FieldError::message
                ));

            throw new BusinessValidationException(
                "User validation failed",
                fieldErrors
            );
        }

        User user = result.orElseThrow();
        logger.info("Created user: {}", user.id());
    }
}
```

---

## Trade-offs Analysis

### Advantages of Sealed Result Types

| Aspect | Benefit | Details |
|--------|---------|---------|
| **Type Safety** | ✅ Compiler-enforced error handling | Pattern matching ensures all error cases are handled |
| **Explicit Control Flow** | ✅ Errors visible in signatures | `Result<User>` vs `User throws XException` |
| **Performance** | ✅ No stack traces | Result creation is cheap (just object allocation) |
| **Functional Composition** | ✅ Clean chaining | `map`, `flatMap`, `fold` enable railway-oriented programming |
| **Testability** | ✅ Errors are values | Easy to test without exception mocking |
| **Modern Java** | ✅ Leverages Java 25 features | Sealed types, pattern matching, records |
| **Readability** | ✅ Clear success/error paths | Switch expressions make intent obvious |

### Disadvantages of Sealed Result Types

| Aspect | Challenge | Mitigation |
|--------|-----------|------------|
| **Learning Curve** | ⚠️ Developers need to learn pattern | Good documentation, examples, IDE support |
| **Verbosity** | ⚠️ More code for simple cases | Functional helpers reduce boilerplate |
| **Backwards Compatibility** | ⚠️ Breaking change from exceptions | Provide both APIs during migration |
| **Interop with Exception-Based Code** | ⚠️ Need to convert to exceptions | Provide `.toException()` bridge method |
| **Stack Traces** | ⚠️ No automatic stack capture | Provide `.captureStackTrace()` option if needed |
| **Framework Integration** | ⚠️ Some frameworks expect exceptions | Bridge methods handle this |

### Performance Comparison

```
Exception Creation (with stack trace):
- Time: ~5-10 microseconds
- Memory: ~5-10 KB per exception
- Impact: Significant in tight loops

Result Creation:
- Time: ~50-100 nanoseconds (100x faster)
- Memory: ~100 bytes per result
- Impact: Negligible

For 1 million error cases:
- Exceptions: ~5-10 seconds, ~5-10 GB memory
- Results: ~50-100 milliseconds, ~100 MB memory
```

---

## Implementation Plan

### Week 1: Core Result Types

**Day 1-2: Sealed Interface Hierarchy**
- [ ] Create `Result<T>` sealed interface
- [ ] Create `ErrorResult` sealed interface
- [ ] Define all error record types
- [ ] Implement `Success<T>` record
- [ ] Unit tests for type hierarchy

**Day 3-4: Functional Methods**
- [ ] Implement `map`, `flatMap`, `filter`
- [ ] Implement `fold`, `onSuccess`, `onError`
- [ ] Implement `orElse`, `orElseGet`, `orElseThrow`
- [ ] Add comprehensive tests
- [ ] Performance benchmarks

**Day 5: ResultParser**
- [ ] Create `ResultParser` replacing `ErrorResponseParser`
- [ ] Parse HTTP responses to Result types
- [ ] Integration tests
- [ ] Documentation

### Week 2: Template Integration

**Day 1-2: Template Updates**
- [ ] Update `apiClient.mustache` to return `Result<T>`
- [ ] Add deprecated exception-based overloads
- [ ] Update JavaDoc with examples
- [ ] Generate test SDKs

**Day 3-4: Testing**
- [ ] Update `ManifestoComplianceIT` for result types
- [ ] Add pattern matching tests
- [ ] Test functional composition
- [ ] Integration tests with real APIs

**Day 5: Documentation**
- [ ] Update README with result type guide
- [ ] Create migration guide
- [ ] Add example projects
- [ ] Code review and polish

### Week 3: Polish & Release

**Day 1-3: Advanced Features**
- [ ] Add async result support (if needed)
- [ ] Performance optimizations
- [ ] Spring Boot integration examples
- [ ] Complete test coverage

**Day 4-5: Release Preparation**
- [ ] Final documentation review
- [ ] Release notes
- [ ] Migration guide finalization
- [ ] Version 2.0.0 release

---

## Open Questions

### Q1: Should we support both exception-based and result-based APIs?

**Options:**

A) **Dual API (Recommended for v2.0)**
```java
// New result-based API (default)
Result<User> createUser(User user);

// Deprecated exception-based API
@Deprecated(since = "2.0", forRemoval = true)
User createUserUnsafe(User user) throws IOException, InterruptedException;
```

B) **Result-only API (for v3.0)**
```java
// Only result-based API
Result<User> createUser(User user);

// Users call .orElseThrow() if they want exceptions
User user = api.createUser(newUser).orElseThrow();
```

**Recommendation**: Start with **Option A** for backwards compatibility, transition to **Option B** in v3.0.

### Q2: Should Result types be in the same module or separate?

**Options:**

A) **Same Module**: `openapi-sdk-runtime-java` contains both
- Pros: Simpler dependency management
- Cons: Larger module

B) **Separate Module**: `openapi-sdk-result-types`
- Pros: Clean separation, can be used independently
- Cons: Additional dependency

**Recommendation**: **Option A** - Keep in same module for simplicity.

### Q3: How to handle async operations?

**Options:**

A) **CompletableFuture<Result<T>>**
```java
CompletableFuture<Result<User>> createUserAsync(User user);
```

B) **Result<CompletableFuture<T>>**
```java
Result<CompletableFuture<User>> createUserAsync(User user);
```

C) **Defer Async (Recommended for MVP)**
- Focus on synchronous Result API first
- Add async in v2.1 after gathering feedback

**Recommendation**: **Option C** - Skip async for MVP (consistent with current decision to skip async).

### Q4: Should we provide monadic laws guarantees?

**Options:**

A) **Full Monad**: Guarantee left identity, right identity, associativity
```java
// Left identity: Result.success(a).flatMap(f) == f(a)
// Right identity: m.flatMap(Result::success) == m
// Associativity: m.flatMap(f).flatMap(g) == m.flatMap(x -> f(x).flatMap(g))
```

B) **Pragmatic Approach**: Provide functional methods without strict guarantees

**Recommendation**: **Option A** - Guarantee monadic laws for predictability.

### Q5: How to handle multi-error scenarios?

**Options:**

A) **First Error Only**: Result contains only the first error encountered

B) **Error Accumulation**: `ValidationError` contains all field errors
```java
// Already supported for field-level validation errors
ValidationError(
    int status,
    String title,
    String detail,
    Optional<String> instance,
    List<FieldError> fieldErrors  // Multiple field errors
)
```

C) **Composite Result**: `Result<T, List<Error>>` (complex)

**Recommendation**: **Option B** - Already handles multiple field errors, sufficient for API use cases.

---

## Success Criteria

### Technical Criteria

- [ ] All result types compile and pass Spotless formatting
- [ ] 100% test coverage for Result types
- [ ] Pattern matching works with all error types
- [ ] Functional composition works (map, flatMap, fold)
- [ ] Performance: Result creation <100ns, exception creation >5μs
- [ ] Backwards compatibility: Exception bridge methods work

### Documentation Criteria

- [ ] Complete JavaDoc for all public APIs
- [ ] Migration guide from exceptions to results
- [ ] 5+ practical code examples in docs
- [ ] Spring Boot integration example
- [ ] Retry logic example with rate limiting

### Usability Criteria

- [ ] Developers can handle errors in <5 lines of code
- [ ] Pattern matching provides exhaustiveness checking
- [ ] IDE autocomplete works for all result methods
- [ ] Error messages are clear and actionable

---

## References

### Manifesto Sections

- **Section 4.1**: Standard Error Schema (basis for error record types)
- **Section 3.4**: Retry-After handling (RateLimitExceeded, ServerError)
- **Section 10.1**: Rate limiting (RateLimitExceeded with timing info)

### Design Patterns

- **Railway-Oriented Programming**: Scott Wlaschin's functional error handling
- **Sealed Types**: Java 17+ sealed classes and interfaces
- **Pattern Matching**: Java 21+ pattern matching for switch
- **Monadic Result**: Rust's `Result<T, E>`, Haskell's `Either`

### Java 25 Features Used

- **Sealed Interfaces**: `sealed interface Result permits ...`
- **Records**: Immutable data carriers for Success and Error types
- **Pattern Matching for Switch**: Destructuring in switch expressions
- **Optional**: For nullable fields like instance URI

---

## Next Steps

1. **Review this design document** with team/stakeholders
2. **Decide on open questions** (dual API, async support, etc.)
3. **Create implementation branch**: `feature/sealed-result-types`
4. **Begin Week 1 implementation** following the plan above
5. **Gather feedback** on ergonomics and API design

**Estimated Timeline**: 3 weeks to production-ready v2.0.0 with result types.

---

**End of Design Document**
