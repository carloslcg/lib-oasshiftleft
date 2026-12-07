# OpenAPI SDK Generator - Implementation Plan

**Version**: 1.0.0
**Created**: 2025-01-24
**Status**: ✅ Implemented (Evolved to `Result<T>`)

> **As-Built Note**: Implemented in `openapi-sdk-generator-core` (`ManifestoJavaGenerator` extending `AbstractJavaCodegen` with 9 detectors in `ManifestoAnalyzer`) and `openapi-sdk-runtime-java`. Two key design evolutions occurred after this plan was written:
> 1. **Error Handling**: Generated SDK methods return the sealed `Result<T>` type instead of throwing exceptions (see [`docs/design/result-type.md`](result-type.md)).
> 2. **Maven Plugin**: Users invoke `manifesto-java` via the standard `openapi-generator-maven-plugin` rather than a separate `openapi-sdk-generator-maven-plugin` module.
>
> For current usage and dependency versions, see [`openapi-sdk-generator-core/README.md`](../../openapi-sdk-generator-core/README.md) and root [`pom.xml`](../../pom.xml).

---

## Table of Contents

1. [Executive Summary](#executive-summary)
2. [Architecture Overview](#architecture-overview)
3. [Technology Stack](#technology-stack)
4. [Module Structure](#module-structure)
5. [Core Components](#core-components)
6. [Template System Design](#template-system-design)
7. [Code Generation Pipeline](#code-generation-pipeline)
8. [Maven Plugin Design](#maven-plugin-design)
9. [Generated SDK Architecture](#generated-sdk-architecture)
10. [Implementation Phases](#implementation-phases)
11. [Testing Strategy](#testing-strategy)
12. [Open Questions & Decisions](#open-questions--decisions)

---

## Executive Summary

### Vision

Build a **manifesto-aware OpenAPI SDK generator** that produces type-safe, feature-rich Java client libraries following the standards established in the OpenAPI Standards Manifesto. The generator will complement the existing validation framework by enabling automated SDK generation from validated OpenAPI specifications.

### Key Differentiators

1. **Manifesto-Aware**: Generated SDKs leverage knowledge of manifesto standards (standard error schemas, security patterns, pagination conventions)
   - **100% manifesto coverage**: All 41 manifesto rules addressed (30 in SDK generator, 41 in validation framework)
   - **Automatic pattern detection**: `ManifestoAnalyzer` identifies compliant patterns and generates optimized code
   - **Runtime enforcement**: Generated SDKs enforce manifesto patterns (ETags, rate limits, typed errors)

2. **Type-Safe by Design**: Full compile-time type checking with Java records, sealed types, and pattern matching (Java 25 features)

3. **Flexible HTTP Abstraction**: Pluggable HTTP client layer supporting Java HttpClient, OkHttp, Apache HttpClient

4. **Synchronous Operations**: Focused on synchronous API calls for simplicity and clarity

5. **Rich Error Handling**: Typed exceptions matching manifesto's standard Error schema with field-level validation errors
   - Field-level validation errors via `ValidationException.getFieldErrors()`
   - Rate limit exceptions with automatic retry calculation
   - Location header extraction for POST 201 responses

### Design Decisions (Based on Discovery)

| Aspect | Decision | Rationale |
|--------|----------|-----------|
| **Base Generator** | **Extend OpenAPI Generator `java` generator** ✅ | Reuse battle-tested infrastructure, focus on manifesto enhancements |
| **Target Language** | Java only (MVP) | Leverage existing Java 25 codebase, validate approach before multi-language expansion |
| **Integration** | Custom generator extending `AbstractJavaCodegen` | Inherit OpenAPI Generator features, override/enhance for manifesto compliance |
| **Approach** | **Reuse existing templates + manifesto enhancements** | Proven Mustache templates from `java` generator, add manifesto-aware customizations |
| **Interface** | OpenAPI Generator Maven Plugin + custom generator | Standard `openapi-generator-maven-plugin` with our custom generator class |
| **HTTP Client** | Pluggable/configurable | Maximum flexibility, no forced dependency choices |
| **Async Support** | Synchronous only (MVP) | Skipped async to focus on core SDK generation functionality |
| **Error Handling** | Typed exceptions | Generate `ValidationException`, `AuthenticationException`, etc. from OpenAPI spec |
| **Maven Plugin** | Reuse OpenAPI Generator plugin | Extends `openapi-generator-maven-plugin`, not building standalone |
| **Features** | Request builders, serialization, auth, errors | Complete SDK feature set for production use |

---

## Extension Strategy: Building on OpenAPI Generator

### Why Extend Instead of Build from Scratch?

**OpenAPI Generator** (https://github.com/OpenAPITools/openapi-generator) is a mature, battle-tested code generation framework with:

- ✅ **60+ language generators** (including Java, Python, TypeScript, Go, etc.)
- ✅ **Proven template system** with Mustache templates
- ✅ **Extensive configuration options** (serialization libraries, HTTP clients, etc.)
- ✅ **Active community** (14K+ GitHub stars, 500+ contributors)
- ✅ **Production-ready** (used by thousands of companies)
- ✅ **Maven/Gradle plugin support** built-in

**Our Approach**: Extend the existing `java` generator (`AbstractJavaCodegen`) and add manifesto-aware enhancements:

```java
package org.acme.openapi.generator;

import org.openapitools.codegen.languages.AbstractJavaCodegen;

/**
 * Manifesto-aware Java SDK generator extending OpenAPI Generator.
 * Inherits all standard Java generation capabilities and adds:
 * - Manifesto pattern detection (ManifestoAnalyzer)
 * - Enhanced error handling (typed exceptions per manifesto)
 * - Rate limiting support (RateLimitInfo, RateLimitExceededException)
 * - ETag support (optimistic locking)
 * - Location header handling (POST 201 responses)
 */
public class ManifestoJavaGenerator extends AbstractJavaCodegen {

    @Override
    public void processOpts() {
        super.processOpts();

        // Add manifesto-aware processing
        ManifestoPatterns patterns = ManifestoAnalyzer.analyze(openAPI);

        // Inject manifesto patterns into template context
        additionalProperties.put("manifestoPatterns", patterns);
        additionalProperties.put("hasManifestoErrorSchema", patterns.errorSchema().isManifestoCompliant());
        additionalProperties.put("hasCursorPagination", patterns.paginationPattern() == CURSOR);
        additionalProperties.put("hasRateLimiting", patterns.rateLimitPattern().hasSupport());
        additionalProperties.put("hasETagSupport", patterns.etagPattern().hasSupport());
    }

    @Override
    public String toApiName(String name) {
        // Customize API client naming if needed
        return super.toApiName(name) + "Client";
    }

    @Override
    public Map<String, Object> postProcessOperationsWithModels(Map<String, Object> objs, List<Object> allModels) {
        // Enhance operation models with manifesto-specific data
        Map<String, Object> operations = super.postProcessOperationsWithModels(objs, allModels);

        // Add rate limit handling to operations
        // Add ETag support to GET/PUT/PATCH operations
        // Add Location header handling to POST operations

        return operations;
    }
}
```

### What We Reuse from OpenAPI Generator

| Component | Source | What We Get |
|-----------|--------|-------------|
| **Core Generation Engine** | `openapi-generator-core` | OpenAPI spec parsing, model building, template rendering |
| **Java Base Generator** | `AbstractJavaCodegen` | Java-specific type mapping, naming conventions, package structure |
| **Template System** | Mustache templates | Proven templates for models, APIs, supporting files |
| **HTTP Client Support** | Built-in libraries | OkHttp, Retrofit, RestTemplate, WebClient, Java HttpClient |
| **Serialization** | Built-in libraries | Jackson, Gson, JSON-B support |
| **Maven Plugin** | `openapi-generator-maven-plugin` | Build integration, configuration, lifecycle |
| **CLI** | `openapi-generator-cli` | Command-line interface for generation |

### What We Add (Manifesto Enhancements)

| Component | Implementation | Purpose |
|-----------|----------------|---------|
| **ManifestoAnalyzer** | Custom analyzer | Detect manifesto patterns (error schema, pagination, auth, etc.) |
| **Enhanced Templates** | Custom Mustache templates | Add manifesto-aware features to generated code |
| **Runtime Library** | `openapi-sdk-runtime-java` | RateLimitInfo, ETag, CreationResult, typed exceptions |
| **Custom Exceptions** | Template-generated | Manifesto-compliant error handling with field-level details |
| **Documentation Quality** | Template enhancements | Better JavaDoc from OpenAPI descriptions + operationIds |

---

## Architecture Overview

### High-Level Architecture (Extending OpenAPI Generator)

```
┌─────────────────────────────────────────────────────────────────┐
│                      USER PROJECT (Maven)                       │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │ pom.xml with openapi-generator-maven-plugin               │  │
│  │ <configuration>                                            │  │
│  │   <inputSpec>src/main/resources/api.yaml</inputSpec>      │  │
│  │   <generatorName>manifesto-java</generatorName>  ⭐ Custom│  │
│  │   <library>native</library>                                │  │
│  │   <configOptions>                                          │  │
│  │     <useJava25>true</useJava25>                            │  │
│  │     <manifestoCompliance>true</manifestoCompliance>        │  │
│  │   </configOptions>                                         │  │
│  │ </configuration>                                           │  │
│  │ <dependencies>                                             │  │
│  │   <dependency>                                             │  │
│  │     <groupId>org.acme</groupId>                            │  │
│  │     <artifactId>openapi-sdk-generator-core</artifactId> ⭐│  │
│  │   </dependency>                                            │  │
│  │ </dependencies>                                            │  │
│  └───────────────────────────────────────────────────────────┘  │
│                           │                                      │
│                           ▼                                      │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │ Generated SDK (target/generated-sources/openapi)          │  │
│  │ ├── api/                                                   │  │
│  │ │   └── UserApi.java (manifesto-aware methods)            │  │
│  │ ├── model/                                                 │  │
│  │ │   ├── User.java (Java 25 record)                        │  │
│  │ │   └── CreateUserRequest.java (Java 25 record)           │  │
│  │ ├── auth/                                                  │  │
│  │ │   ├── ApiKeyAuth.java                                    │  │
│  │ │   └── HttpBearerAuth.java                                │  │
│  │ └── (inherits from OpenAPI Generator standard structure)   │  │
│  └───────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│           OPENAPI-SDK-GENERATOR-MAVEN-PLUGIN                    │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │ GenerateMojo (Maven plugin entry point)                   │  │
│  │ - Loads OpenAPI spec                                       │  │
│  │ - Invokes code generator                                   │  │
│  │ - Writes generated files to outputDir                      │  │
│  └─────────────────────┬───────────────────────────────────────┘  │
│                        │                                          │
│                        ▼                                          │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │ Code Generation Engine (openapi-sdk-generator-core)       │  │
│  │ ┌───────────────────────────────────────────────────────┐ │  │
│  │ │ 1. OpenAPI Parser → Load & validate spec              │ │  │
│  │ └───────────────────┬───────────────────────────────────┘ │  │
│  │                     ▼                                       │  │
│  │ ┌───────────────────────────────────────────────────────┐ │  │
│  │ │ 2. Code Model Builder → Transform to language-agnostic │ │  │
│  │ │    data structures (operations, schemas, parameters)   │ │  │
│  │ └───────────────────┬───────────────────────────────────┘ │  │
│  │                     ▼                                       │  │
│  │ ┌───────────────────────────────────────────────────────┐ │  │
│  │ │ 3. Template Engine (Mustache) → Apply templates       │ │  │
│  │ │    - api.mustache → API client classes                 │ │  │
│  │ │    - model.mustache → Data model records               │ │  │
│  │ │    - exception.mustache → Exception classes            │ │  │
│  │ └───────────────────┬───────────────────────────────────┘ │  │
│  │                     ▼                                       │  │
│  │ ┌───────────────────────────────────────────────────────┐ │  │
│  │ │ 4. File Writer → Write generated Java files            │ │  │
│  │ └───────────────────────────────────────────────────────┘ │  │
│  └───────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

### Code Generation Flow

```
OpenAPI Spec (YAML/JSON)
       │
       ▼
┌──────────────────┐
│ OpenAPI Parser   │ (Swagger Parser v3)
│ - Parse spec     │
│ - Resolve $refs  │
└────────┬─────────┘
         │
         ▼
┌──────────────────────────────┐
│ Code Model Builder           │
│ - Extract operations         │
│ - Build operation models     │
│ - Extract schemas            │
│ - Build schema models        │
│ - Analyze security schemes   │
│ - Detect manifesto patterns  │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Manifesto Analyzer           │
│ - Detect error schema        │
│ - Identify pagination        │
│ - Extract auth schemes       │
│ - Find common patterns       │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Template Context Builder     │
│ - operations: List<Operation>│
│ - models: List<Schema>       │
│ - exceptions: List<Error>    │
│ - config: GeneratorConfig    │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Mustache Template Engine     │
│ - api.mustache               │
│ - model.mustache             │
│ - exception.mustache         │
│ - http-client.mustache       │
└────────┬─────────────────────┘
         │
         ▼
┌──────────────────────────────┐
│ Java File Writer             │
│ - Format with Google Format  │
│ - Add import optimization    │
│ - Write to output directory  │
└──────────────────────────────┘
         │
         ▼
Generated Java SDK
```

---

## Technology Stack

### Core Dependencies

**Key Decision**: We extend OpenAPI Generator instead of building from scratch

```xml
<properties>
    <maven.compiler.release>25</maven.compiler.release>

    <!-- ✅ OpenAPI Generator - BASE FRAMEWORK (we extend this) -->
    <openapi-generator.version>7.10.0</openapi-generator.version>

    <!-- Already included in openapi-generator-core -->
    <!-- <swagger-parser.version>2.1.22</swagger-parser.version> -->
    <!-- <mustache.version>0.9.10</mustache.version> -->

    <!-- Code Formatting -->
    <google-java-format.version>1.24.0</google-java-format.version>

    <!-- JSON Processing -->
    <jackson.version>2.18.3</jackson.version>

    <!-- Testing -->
    <junit.version>5.10.1</junit.version>
    <assertj.version>3.27.6</assertj.version>
    <jqwik.version>1.8.2</jqwik.version>
</properties>

<dependencies>
    <!-- ✅ Extend OpenAPI Generator -->
    <dependency>
        <groupId>org.openapitools</groupId>
        <artifactId>openapi-generator</artifactId>
        <version>${openapi-generator.version}</version>
    </dependency>

    <!-- ✅ Our runtime library (manifesto-aware classes) -->
    <dependency>
        <groupId>org.acme</groupId>
        <artifactId>openapi-sdk-runtime-java</artifactId>
        <version>1.0-SNAPSHOT</version>
    </dependency>
</dependencies>
```

### Why Extend OpenAPI Generator?

| Aspect | Reuse from OpenAPI Generator | Our Addition |
|--------|------------------------------|--------------|
| **OpenAPI Parsing** | ✅ `swagger-parser` integrated | ❌ None needed |
| **Template Engine** | ✅ Mustache with proven templates | ✅ Add manifesto-aware template enhancements |
| **Type Mapping** | ✅ `AbstractJavaCodegen` handles 90% | ✅ Override for Java 25 records |
| **HTTP Clients** | ✅ OkHttp, Retrofit, Java HttpClient, etc. | ❌ Reuse existing |
| **Serialization** | ✅ Jackson, Gson, JSON-B support | ❌ Reuse Jackson config |
| **CLI/Maven Plugin** | ✅ `openapi-generator-maven-plugin` | ✅ Register our custom generator |
| **Naming Conventions** | ✅ Java package, class, method naming | ✅ Minor customizations |
| **Model Generation** | ✅ POJOs with Bean Validation | ✅ Use Java records instead |

---

## Module Structure

### Maven Multi-Module Layout

```
api-sdks/
├── pom.xml                                    # Parent POM
├── OPENAPI-STANDARDS-MANIFESTO.md
├── JUNIT5-EXTENSION-DESIGN.md
├── SDK-GENERATOR-PLAN.md                      # This document
│
├── openapi-standards-core/                    # Existing validation framework
│   └── ... (unchanged)
│
├── openapi-standards-examples/                # Existing examples
│   └── ... (unchanged)
│
├── openapi-sdk-generator-core/                # 🆕 NEW: Manifesto-aware generator (extends OpenAPI Generator)
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/org/acme/openapi/generator/
│       │   │   ├── ManifestoJavaGenerator.java # ✅ Extends AbstractJavaCodegen
│       │   │   │                                # Main entry point - inherits 90% from parent
│       │   │   ├── analyzer/                    # ✅ Our manifesto detection logic
│       │   │   │   ├── ManifestoAnalyzer.java
│       │   │   │   ├── ErrorSchemaDetector.java
│       │   │   │   ├── PaginationDetector.java
│       │   │   │   ├── RateLimitDetector.java
│       │   │   │   ├── ETagDetector.java
│       │   │   │   ├── UriConventionDetector.java
│       │   │   │   ├── ResourceNamingDetector.java
│       │   │   │   ├── AuthSchemeAnalyzer.java
│       │   │   │   └── DocumentationAnalyzer.java
│       │   │   ├── model/                       # ✅ Our manifesto pattern models
│       │   │   │   ├── ManifestoPatterns.java
│       │   │   │   ├── ErrorSchema.java
│       │   │   │   ├── PaginationPattern.java
│       │   │   │   ├── RateLimitPattern.java
│       │   │   │   ├── ETagPattern.java
│       │   │   │   └── ... (other pattern records)
│       │   │   └── util/
│       │   │       ├── StringUtils.java
│       │   │       └── FormatUtils.java
│       │   └── resources/
│       │       └── templates/java/             # Mustache templates
│       │           ├── api.mustache            # API client class
│       │           ├── api-sync.mustache       # Sync operation methods
│       │           ├── api-async.mustache      # Async operation methods
│       │           ├── model.mustache          # Data model record
│       │           ├── exception.mustache      # Exception class
│       │           ├── error.mustache          # Standard error model
│       │           ├── http-client.mustache    # HTTP client interface
│       │           ├── request-builder.mustache # Request builder
│       │           └── auth.mustache           # Auth provider
│       └── test/
│           ├── java/org/acme/openapi/generator/
│           │   ├── SdkGeneratorTest.java
│           │   ├── model/
│           │   │   └── CodeModelBuilderTest.java
│           │   ├── analyzer/
│           │   │   └── ManifestoAnalyzerTest.java
│           │   └── lang/java/
│           │       └── JavaGeneratorTest.java
│           └── resources/
│               ├── fixtures/
│               │   ├── petstore-api.yaml       # Test OpenAPI specs
│               │   └── user-management-api.yaml
│               └── expected/                   # Expected generated code
│                   └── java/
│                       ├── UserApiClient.java
│                       └── User.java
│
├── openapi-sdk-generator-maven-plugin/        # 🆕 NEW: Maven plugin
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/org/acme/maven/
│       │   │   ├── GenerateMojo.java          # Main Mojo
│       │   │   └── SdkGeneratorMojo.java      # Legacy naming support
│       │   └── resources/
│       │       └── META-INF/maven/
│       │           └── plugin.xml
│       └── test/
│           └── java/org/acme/maven/
│               └── GenerateMojoTest.java
│
└── openapi-sdk-runtime-java/                  # 🆕 NEW: Runtime library
    ├── pom.xml
    └── src/
        ├── main/java/org/acme/openapi/runtime/
        │   ├── http/
        │   │   ├── HttpClient.java            # HTTP client abstraction
        │   │   ├── HttpRequest.java
        │   │   ├── HttpResponse.java
        │   │   ├── HttpMethod.java
        │   │   ├── HttpHeaders.java           # 🆕 Header constants and utilities
        │   │   ├── RateLimitInfo.java         # 🆕 Rate limit metadata (Manifesto 10.1)
        │   │   ├── ETag.java                  # 🆕 ETag value object (Manifesto 8.1)
        │   │   ├── CreationResult.java        # 🆕 201 response with Location (Manifesto 2.2)
        │   │   └── providers/
        │   │       ├── JavaHttpClientProvider.java
        │   │       ├── OkHttpClientProvider.java
        │   │       └── ApacheHttpClientProvider.java
        │   ├── auth/
        │   │   ├── Authentication.java        # Auth provider interface
        │   │   ├── BearerAuth.java
        │   │   ├── ApiKeyAuth.java
        │   │   └── OAuth2Auth.java
        │   ├── exceptions/
        │   │   ├── ApiException.java          # Base exception
        │   │   ├── ErrorResponse.java         # Manifesto error model (Section 4.1)
        │   │   ├── FieldError.java            # Field validation error
        │   │   └── RateLimitExceededException.java  # 🆕 429 with retry info (Manifesto 3.2)
        │   ├── serialization/
        │   │   ├── JsonSerializer.java        # JSON ser/deser
        │   │   └── JacksonJsonSerializer.java
        │   └── RequestBuilder.java            # 🆕 Enhanced fluent request builder
        └── test/
            └── java/org/acme/openapi/runtime/
                ├── http/
                │   ├── HttpClientTest.java
                │   ├── RateLimitInfoTest.java
                │   └── ETagTest.java
                └── auth/
                    └── BearerAuthTest.java
```

### Module Dependencies

```
openapi-sdk-generator-maven-plugin
         │
         ├─ depends on ─→ openapi-sdk-generator-core
         │                        │
         │                        └─ depends on ─→ swagger-parser, mustache
         │
         └─ (transitively includes) ─→ openapi-sdk-runtime-java (in generated SDK)


Generated SDK Project
         │
         └─ runtime dependency ─→ openapi-sdk-runtime-java
                                           │
                                           └─ optional dependencies ─→ jackson, okhttp, etc.
```

---

## Core Components

### 1. SdkGenerator (Entry Point)

```java
package org.acme.openapi.generator;

import io.swagger.v3.oas.models.OpenAPI;
import org.acme.openapi.generator.config.GeneratorConfig;

import java.nio.file.Path;

/**
 * Main entry point for SDK generation.
 * Orchestrates the entire code generation process.
 */
public final class SdkGenerator {

    private final GeneratorConfig config;

    public SdkGenerator(GeneratorConfig config) {
        this.config = config;
    }

    /**
     * Generate SDK from OpenAPI specification.
     *
     * @param spec OpenAPI specification (pre-parsed)
     * @param outputDir Target directory for generated code
     * @return GenerationResult with generated files and statistics
     */
    public GenerationResult generate(OpenAPI spec, Path outputDir) {
        // 1. Build code model from OpenAPI spec
        CodeModel codeModel = CodeModelBuilder.build(spec, config);

        // 2. Analyze manifesto patterns
        ManifestoPatterns patterns = ManifestoAnalyzer.analyze(spec);

        // 3. Build template context
        TemplateContext context = ContextBuilder.build(codeModel, patterns, config);

        // 4. Generate files using templates
        List<GeneratedFile> files = TemplateEngine.generate(context, config);

        // 5. Write files to output directory
        FileWriter.write(files, outputDir);

        return new GenerationResult(files, codeModel, patterns);
    }
}
```

### 2. CodeModel (Language-Agnostic Representation)

```java
package org.acme.openapi.generator.model;

import java.util.List;

/**
 * Language-agnostic representation of API specification.
 * Intermediate layer between OpenAPI and target language.
 */
public record CodeModel(
    ApiInfo info,
    List<Operation> operations,
    List<Schema> schemas,
    List<SecurityScheme> securitySchemes,
    ErrorSchema errorSchema,
    PaginationPattern paginationPattern
) {

    /**
     * Group operations by tag for API client organization.
     */
    public Map<String, List<Operation>> operationsByTag() {
        return operations.stream()
            .collect(Collectors.groupingBy(Operation::tag));
    }

    /**
     * Find all operations that return the given schema.
     */
    public List<Operation> operationsReturning(Schema schema) {
        return operations.stream()
            .filter(op -> op.successResponse().schema().equals(schema))
            .toList();
    }
}

/**
 * Represents a single API operation (path + HTTP method).
 */
public record Operation(
    String operationId,
    String httpMethod,
    String path,
    String tag,
    String summary,
    String description,
    List<Parameter> parameters,
    RequestBody requestBody,
    Response successResponse,
    List<Response> errorResponses,
    List<String> securityRequirements,
    boolean deprecated
) {

    /**
     * Generate Java method name from operation ID.
     * Example: "getUserById" from OpenAPI operationId
     */
    public String methodName() {
        return JavaNaming.toMethodName(operationId);
    }

    /**
     * Does this operation require a request body?
     */
    public boolean hasRequestBody() {
        return requestBody != null && requestBody.required();
    }
}

/**
 * Represents an API schema/model.
 */
public record Schema(
    String name,
    String description,
    SchemaType type,
    List<Property> properties,
    List<String> required,
    Schema baseSchema  // For inheritance (allOf)
) {

    /**
     * Generate Java class name.
     * Example: "User" from schema name "User"
     */
    public String className() {
        return JavaNaming.toClassName(name);
    }

    /**
     * Is this schema a simple type or complex object?
     */
    public boolean isComplexObject() {
        return type == SchemaType.OBJECT && !properties.isEmpty();
    }
}
```

### 3. ManifestoAnalyzer (Pattern Detection)

```java
package org.acme.openapi.generator.analyzer;

import io.swagger.v3.oas.models.OpenAPI;

/**
 * Analyzes OpenAPI spec for manifesto-compliant patterns.
 * Enables smart SDK generation based on detected standards.
 *
 * Maps to manifesto sections:
 * - Error Schema: Section 4.1 (Standard Error Schema)
 * - Pagination: Section 5 (Cursor vs Offset pagination)
 * - Auth Schemes: Section 9.1 (Authentication & Authorization)
 * - Versioning: Section 1.3 (Versioning Strategy)
 * - URI Conventions: Section 1.2 (URI Structure - kebab-case)
 * - Resource Naming: Section 1.1 (Plural nouns for collections)
 * - Rate Limiting: Section 10.1 (Rate limit headers)
 * - ETag Support: Section 8.1 (ETag for caching/concurrency)
 * - Documentation: Section 13 (Completeness standards)
 */
public final class ManifestoAnalyzer {

    public static ManifestoPatterns analyze(OpenAPI spec) {
        return new ManifestoPatterns(
            ErrorSchemaDetector.detect(spec),
            PaginationDetector.detect(spec),
            AuthSchemeAnalyzer.analyze(spec),
            VersioningDetector.detect(spec),
            UriConventionDetector.detect(spec),
            ResourceNamingDetector.detect(spec),
            RateLimitDetector.detect(spec),
            ETagDetector.detect(spec),
            DocumentationAnalyzer.analyze(spec)
        );
    }
}

/**
 * Detects standard error schema from manifesto.
 */
class ErrorSchemaDetector {

    public static ErrorSchema detect(OpenAPI spec) {
        // Look for components/schemas/Error with manifesto structure
        Schema errorSchema = spec.getComponents()
            .getSchemas()
            .get("Error");

        if (errorSchema != null && hasManifestoErrorStructure(errorSchema)) {
            return new ErrorSchema(
                true,  // manifesto-compliant
                "Error",
                extractFieldErrorType(errorSchema)
            );
        }

        return ErrorSchema.nonCompliant();
    }

    private static boolean hasManifestoErrorStructure(Schema schema) {
        // Check for required fields: status, title, detail
        return schema.getRequired() != null &&
            schema.getRequired().containsAll(List.of("status", "title", "detail"));
    }
}

/**
 * Detects pagination patterns (cursor vs offset).
 * Manifesto Section 5: Pagination
 */
class PaginationDetector {

    public static PaginationPattern detect(OpenAPI spec) {
        // Analyze list operations for pagination parameters
        boolean hasCursorPagination = spec.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .flatMap(op -> op.getParameters().stream())
            .anyMatch(param -> "cursor".equals(param.getName()));

        boolean hasOffsetPagination = spec.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .flatMap(op -> op.getParameters().stream())
            .anyMatch(param -> "offset".equals(param.getName()));

        if (hasCursorPagination) {
            return PaginationPattern.cursor();
        } else if (hasOffsetPagination) {
            return PaginationPattern.offset();
        } else {
            return PaginationPattern.none();
        }
    }
}

/**
 * Detects URI naming conventions (kebab-case, camelCase, snake_case).
 * Manifesto Section 1.2: URI Structure
 */
class UriConventionDetector {

    public static UriConventions detect(OpenAPI spec) {
        Map<NamingConvention, Integer> conventionCounts = new HashMap<>();

        spec.getPaths().keySet().forEach(path -> {
            Arrays.stream(path.split("/"))
                .filter(segment -> !segment.isEmpty() && !segment.startsWith("{"))
                .forEach(segment -> {
                    NamingConvention convention = detectSegmentConvention(segment);
                    conventionCounts.merge(convention, 1, Integer::sum);
                });
        });

        // Determine dominant convention
        NamingConvention dominantConvention = conventionCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(NamingConvention.UNKNOWN);

        boolean isConsistent = conventionCounts.size() == 1;

        return new UriConventions(
            dominantConvention,
            isConsistent,
            dominantConvention == NamingConvention.KEBAB_CASE  // manifesto compliant
        );
    }

    private static NamingConvention detectSegmentConvention(String segment) {
        if (segment.contains("-")) return NamingConvention.KEBAB_CASE;
        if (segment.contains("_")) return NamingConvention.SNAKE_CASE;
        if (Character.isLowerCase(segment.charAt(0)) &&
            segment.chars().anyMatch(Character::isUpperCase)) {
            return NamingConvention.CAMEL_CASE;
        }
        return NamingConvention.LOWERCASE;
    }
}

/**
 * Detects resource naming patterns (plural vs singular).
 * Manifesto Section 1.1: Resource Naming
 */
class ResourceNamingDetector {

    public static ResourceNamingPatterns detect(OpenAPI spec) {
        List<String> nonCompliantPaths = new ArrayList<>();

        spec.getPaths().keySet().forEach(path -> {
            String[] segments = path.split("/");
            for (int i = 0; i < segments.length; i++) {
                String segment = segments[i];

                // Skip empty, versioning, and parameter segments
                if (segment.isEmpty() || segment.startsWith("v") || segment.startsWith("{")) {
                    continue;
                }

                // Check if collection resource (followed by {id} parameter)
                boolean isCollection = (i + 1 < segments.length &&
                                       segments[i + 1].startsWith("{"));

                if (isCollection && !isPluralNoun(segment)) {
                    nonCompliantPaths.add(path);
                }
            }
        });

        boolean allCompliant = nonCompliantPaths.isEmpty();

        return new ResourceNamingPatterns(
            allCompliant,
            nonCompliantPaths
        );
    }

    private static boolean isPluralNoun(String word) {
        // Simple heuristic - real implementation would use NLP library
        return word.endsWith("s") || word.endsWith("ies") ||
               word.endsWith("es") || word.endsWith("data");
    }
}

/**
 * Detects rate limiting header patterns.
 * Manifesto Section 10.1: Rate Limit Headers
 */
class RateLimitDetector {

    public static RateLimitPattern detect(OpenAPI spec) {
        boolean hasRateLimitHeaders = spec.getPaths().values().stream()
            .flatMap(pathItem -> pathItem.readOperations().stream())
            .flatMap(operation -> operation.getResponses().values().stream())
            .flatMap(response -> {
                if (response.getHeaders() != null) {
                    return response.getHeaders().keySet().stream();
                }
                return Stream.empty();
            })
            .anyMatch(header -> header.startsWith("X-RateLimit-") ||
                               header.equals("RateLimit-Limit") ||
                               header.equals("RateLimit-Remaining"));

        boolean uses429Status = spec.getPaths().values().stream()
            .flatMap(pathItem -> pathItem.readOperations().stream())
            .anyMatch(operation -> operation.getResponses().containsKey("429"));

        return new RateLimitPattern(
            hasRateLimitHeaders,
            uses429Status,
            hasRateLimitHeaders && uses429Status  // fully compliant
        );
    }
}

/**
 * Detects ETag support for caching and concurrency control.
 * Manifesto Section 8.1: ETag Support
 */
class ETagDetector {

    public static ETagPattern detect(OpenAPI spec) {
        boolean hasETagHeaders = spec.getPaths().values().stream()
            .flatMap(pathItem -> pathItem.readOperations().stream())
            .filter(operation -> "get".equalsIgnoreCase(operation.getMethod()))
            .flatMap(operation -> operation.getResponses().values().stream())
            .anyMatch(response -> response.getHeaders() != null &&
                                 response.getHeaders().containsKey("ETag"));

        boolean supportsConditionalRequests = spec.getPaths().values().stream()
            .flatMap(pathItem -> pathItem.readOperations().stream())
            .filter(operation -> Arrays.asList("put", "patch", "delete")
                                      .contains(operation.getMethod().toLowerCase()))
            .flatMap(operation -> {
                if (operation.getParameters() != null) {
                    return operation.getParameters().stream();
                }
                return Stream.empty();
            })
            .anyMatch(param -> "If-Match".equalsIgnoreCase(param.getName()) ||
                              "If-None-Match".equalsIgnoreCase(param.getName()));

        return new ETagPattern(
            hasETagHeaders,
            supportsConditionalRequests,
            hasETagHeaders || supportsConditionalRequests  // partial or full support
        );
    }
}

/**
 * Analyzes documentation completeness.
 * Manifesto Section 13: Documentation Standards
 */
class DocumentationAnalyzer {

    public static DocumentationQuality analyze(OpenAPI spec) {
        // Check info object completeness (Section 13.1)
        boolean hasCompleteInfo = spec.getInfo() != null &&
                                 spec.getInfo().getTitle() != null &&
                                 spec.getInfo().getVersion() != null &&
                                 spec.getInfo().getDescription() != null &&
                                 spec.getInfo().getContact() != null;

        // Check operation descriptions (Section 13.2)
        long totalOperations = spec.getPaths().values().stream()
            .mapToLong(path -> path.readOperations().size())
            .sum();

        long documentedOperations = spec.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .filter(op -> op.getSummary() != null && op.getDescription() != null)
            .count();

        // Check operationId presence (Section 13.2)
        long operationsWithId = spec.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .filter(op -> op.getOperationId() != null)
            .count();

        // Check examples (Section 13.3)
        long operationsWithExamples = spec.getPaths().values().stream()
            .flatMap(path -> path.readOperations().stream())
            .filter(this::hasRequestOrResponseExamples)
            .count();

        double descriptionCompleteness = totalOperations > 0 ?
            (double) documentedOperations / totalOperations : 0.0;
        double operationIdCompleteness = totalOperations > 0 ?
            (double) operationsWithId / totalOperations : 0.0;
        double exampleCompleteness = totalOperations > 0 ?
            (double) operationsWithExamples / totalOperations : 0.0;

        return new DocumentationQuality(
            hasCompleteInfo,
            descriptionCompleteness,
            operationIdCompleteness,
            exampleCompleteness,
            descriptionCompleteness >= 0.8 && operationIdCompleteness >= 0.9  // quality threshold
        );
    }

    private boolean hasRequestOrResponseExamples(Operation operation) {
        boolean hasRequestExample = operation.getRequestBody() != null &&
            operation.getRequestBody().getContent() != null &&
            operation.getRequestBody().getContent().values().stream()
                .anyMatch(media -> media.getExample() != null ||
                                  media.getExamples() != null);

        boolean hasResponseExample = operation.getResponses() != null &&
            operation.getResponses().values().stream()
                .filter(response -> response.getContent() != null)
                .flatMap(response -> response.getContent().values().stream())
                .anyMatch(media -> media.getExample() != null ||
                                  media.getExamples() != null);

        return hasRequestExample || hasResponseExample;
    }
}
```

### 4. JavaTypeMapper (OpenAPI Types → Java Types)

```java
package org.acme.openapi.generator.lang.java;

import io.swagger.v3.oas.models.media.Schema;

/**
 * Maps OpenAPI types to Java types.
 */
public final class JavaTypeMapper {

    public static String mapType(Schema<?> schema) {
        return switch (schema.getType()) {
            case "string" -> mapStringType(schema);
            case "integer" -> mapIntegerType(schema);
            case "number" -> mapNumberType(schema);
            case "boolean" -> "Boolean";
            case "array" -> mapArrayType(schema);
            case "object" -> mapObjectType(schema);
            default -> "Object";
        };
    }

    private static String mapStringType(Schema<?> schema) {
        String format = schema.getFormat();
        if (format == null) {
            return "String";
        }

        return switch (format) {
            case "date" -> "java.time.LocalDate";
            case "date-time" -> "java.time.OffsetDateTime";
            case "uuid" -> "java.util.UUID";
            case "email" -> "String";  // Could validate with Bean Validation
            case "uri" -> "java.net.URI";
            default -> "String";
        };
    }

    private static String mapIntegerType(Schema<?> schema) {
        String format = schema.getFormat();
        if ("int64".equals(format)) {
            return "Long";
        }
        return "Integer";
    }

    private static String mapNumberType(Schema<?> schema) {
        String format = schema.getFormat();
        if ("double".equals(format)) {
            return "Double";
        } else if ("float".equals(format)) {
            return "Float";
        }
        return "java.math.BigDecimal";  // Default for precise numbers
    }

    private static String mapArrayType(Schema<?> schema) {
        Schema<?> items = (Schema<?>) schema.getItems();
        String itemType = mapType(items);
        return "java.util.List<" + itemType + ">";
    }

    private static String mapObjectType(Schema<?> schema) {
        // Reference to a defined schema
        if (schema.get$ref() != null) {
            return extractSchemaNameFromRef(schema.get$ref());
        }

        // Generic object or additionalProperties map
        if (schema.getAdditionalProperties() instanceof Schema) {
            Schema<?> additionalProps = (Schema<?>) schema.getAdditionalProperties();
            String valueType = mapType(additionalProps);
            return "java.util.Map<String, " + valueType + ">";
        }

        return "Object";
    }
}
```

### 5. Runtime Library Enhancements (Manifesto Alignment)

#### 5.1 HttpResponse with Rate Limiting & ETag Support

```java
package org.acme.openapi.runtime.http;

import java.util.Optional;

/**
 * Enhanced HTTP response with manifesto-aware metadata extraction.
 * Supports: Rate limiting (Section 10.1), ETag (Section 8.1), Location (Section 2.2)
 */
public interface HttpResponse {

    int statusCode();

    String body();

    HttpHeaders headers();

    /**
     * Extract rate limit information from response headers.
     * Manifesto Section 10.1: Rate Limit Headers
     *
     * @return Rate limit info if headers present, empty otherwise
     */
    default Optional<RateLimitInfo> getRateLimitInfo() {
        return RateLimitInfo.fromHeaders(headers());
    }

    /**
     * Extract ETag from response headers.
     * Manifesto Section 8.1: ETag Support
     *
     * @return ETag if present, empty otherwise
     */
    default Optional<ETag> getETag() {
        return headers().get("ETag").map(ETag::new);
    }

    /**
     * Extract Location header from 201 Created responses.
     * Manifesto Section 2.2: POST Requests
     *
     * @return Location URI if present, empty otherwise
     */
    default Optional<String> getLocation() {
        return headers().get("Location");
    }
}
```

#### 5.2 RateLimitInfo Value Object

```java
package org.acme.openapi.runtime.http;

import java.time.Instant;
import java.util.Optional;

/**
 * Rate limit metadata from response headers.
 * Manifesto Section 10.1: Rate Limit Headers
 *
 * Supports both standard and X-RateLimit-* header conventions:
 * - X-RateLimit-Limit / RateLimit-Limit
 * - X-RateLimit-Remaining / RateLimit-Remaining
 * - X-RateLimit-Reset / RateLimit-Reset
 */
public record RateLimitInfo(
    int limit,
    int remaining,
    Instant resetTime
) {

    /**
     * Extract rate limit info from HTTP headers.
     */
    public static Optional<RateLimitInfo> fromHeaders(HttpHeaders headers) {
        Optional<Integer> limit = headers.get("X-RateLimit-Limit")
            .or(() -> headers.get("RateLimit-Limit"))
            .map(Integer::parseInt);

        Optional<Integer> remaining = headers.get("X-RateLimit-Remaining")
            .or(() -> headers.get("RateLimit-Remaining"))
            .map(Integer::parseInt);

        Optional<Instant> reset = headers.get("X-RateLimit-Reset")
            .or(() -> headers.get("RateLimit-Reset"))
            .map(Long::parseLong)
            .map(Instant::ofEpochSecond);

        if (limit.isPresent() && remaining.isPresent() && reset.isPresent()) {
            return Optional.of(new RateLimitInfo(
                limit.get(),
                remaining.get(),
                reset.get()
            ));
        }

        return Optional.empty();
    }

    /**
     * Calculate percentage of quota remaining.
     */
    public double remainingPercentage() {
        return limit > 0 ? (double) remaining / limit * 100.0 : 0.0;
    }

    /**
     * Check if rate limit is exhausted.
     */
    public boolean isExhausted() {
        return remaining <= 0;
    }

    /**
     * Check if rate limit is close to exhaustion (< 10% remaining).
     */
    public boolean isNearExhaustion() {
        return remainingPercentage() < 10.0;
    }
}
```

#### 5.3 ETag Value Object

```java
package org.acme.openapi.runtime.http;

import java.util.Objects;

/**
 * ETag value for caching and concurrency control.
 * Manifesto Section 8.1: ETag Support
 */
public record ETag(String value) {

    public ETag {
        Objects.requireNonNull(value, "ETag value cannot be null");
    }

    /**
     * Check if this is a weak ETag (starts with W/).
     */
    public boolean isWeak() {
        return value.startsWith("W/");
    }

    /**
     * Check if this is a strong ETag.
     */
    public boolean isStrong() {
        return !isWeak();
    }

    /**
     * Get the unquoted ETag value.
     * Example: "abc123" from "\"abc123\"" or W/"abc123"
     */
    public String unquoted() {
        String val = value;
        if (val.startsWith("W/")) {
            val = val.substring(2);
        }
        return val.replaceAll("^\"|\"$", "");
    }

    @Override
    public String toString() {
        return value;
    }
}
```

#### 5.4 CreationResult Wrapper

```java
package org.acme.openapi.runtime.http;

import java.util.Optional;

/**
 * Result of a POST creation operation (201 Created).
 * Manifesto Section 2.2: POST Requests
 *
 * Captures both the created resource and Location header.
 */
public record CreationResult<T>(
    T resource,
    Optional<String> location,
    Optional<ETag> etag
) {

    public CreationResult(T resource) {
        this(resource, Optional.empty(), Optional.empty());
    }

    public CreationResult(T resource, String location) {
        this(resource, Optional.of(location), Optional.empty());
    }

    /**
     * Create from HTTP response with automatic header extraction.
     */
    public static <T> CreationResult<T> fromResponse(T resource, HttpResponse response) {
        return new CreationResult<>(
            resource,
            response.getLocation(),
            response.getETag()
        );
    }
}
```

#### 5.5 Enhanced RequestBuilder

```java
package org.acme.openapi.runtime;

import org.acme.openapi.runtime.http.*;
import org.acme.openapi.runtime.auth.Authentication;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Fluent builder for HTTP requests with manifesto-aware features.
 * Supports: ETag conditional requests, authentication, custom headers
 */
public final class RequestBuilder {

    private String method;
    private String url;
    private Map<String, String> headers = new HashMap<>();
    private String body;
    private Authentication auth;

    public RequestBuilder method(String method) {
        this.method = method;
        return this;
    }

    public RequestBuilder url(String url) {
        this.url = url;
        return this;
    }

    public RequestBuilder header(String name, String value) {
        this.headers.put(name, value);
        return this;
    }

    public RequestBuilder body(String body) {
        this.body = body;
        return this;
    }

    public RequestBuilder authentication(Authentication auth) {
        this.auth = auth;
        return this;
    }

    /**
     * Add If-Match header for optimistic locking.
     * Manifesto Section 8.1: ETag Support
     */
    public RequestBuilder ifMatch(ETag etag) {
        return header("If-Match", etag.value());
    }

    /**
     * Add If-None-Match header for conditional GET.
     * Manifesto Section 8.1: ETag Support
     */
    public RequestBuilder ifNoneMatch(ETag etag) {
        return header("If-None-Match", etag.value());
    }

    /**
     * Add If-None-Match: * to prevent creation if resource exists.
     * Manifesto Section 8.1: ETag Support
     */
    public RequestBuilder ifNoneMatchAny() {
        return header("If-None-Match", "*");
    }

    public HttpRequest build() {
        // Apply authentication headers if present
        if (auth != null) {
            auth.apply(headers);
        }

        return new HttpRequest(method, url, headers, body);
    }
}
```

#### 5.6 RateLimitExceededException

```java
package org.acme.openapi.runtime.exceptions;

import org.acme.openapi.runtime.http.RateLimitInfo;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Exception for 429 Too Many Requests responses.
 * Manifesto Section 3.2: Client Error Codes
 */
public class RateLimitExceededException extends ApiException {

    private final Optional<RateLimitInfo> rateLimitInfo;
    private final Optional<Duration> retryAfter;

    public RateLimitExceededException(
        ErrorResponse errorResponse,
        RateLimitInfo rateLimitInfo,
        Duration retryAfter
    ) {
        super(429, errorResponse);
        this.rateLimitInfo = Optional.ofNullable(rateLimitInfo);
        this.retryAfter = Optional.ofNullable(retryAfter);
    }

    public RateLimitExceededException(String message, Duration retryAfter) {
        super(429, message);
        this.rateLimitInfo = Optional.empty();
        this.retryAfter = Optional.ofNullable(retryAfter);
    }

    public Optional<RateLimitInfo> getRateLimitInfo() {
        return rateLimitInfo;
    }

    public Optional<Duration> getRetryAfter() {
        return retryAfter;
    }

    /**
     * Calculate when it's safe to retry.
     */
    public Instant calculateRetryTime() {
        return retryAfter
            .map(duration -> Instant.now().plus(duration))
            .or(() -> rateLimitInfo.map(RateLimitInfo::resetTime))
            .orElse(Instant.now().plusSeconds(60));  // Default 60s backoff
    }

    @Override
    public String getMessage() {
        StringBuilder msg = new StringBuilder(super.getMessage());

        retryAfter.ifPresent(duration ->
            msg.append(String.format(" Retry after %d seconds.", duration.toSeconds()))
        );

        rateLimitInfo.ifPresent(info ->
            msg.append(String.format(" Rate limit: %d/%d remaining.",
                info.remaining(), info.limit()))
        );

        return msg.toString();
    }
}
```

---

## Template System Design

### Template Organization

Templates follow OpenAPI Generator conventions with manifesto-specific enhancements:

```
src/main/resources/templates/java/
├── api.mustache                    # Main API client class
├── api-sync.mustache               # Synchronous method template
├── api-async.mustache              # Asynchronous method template
├── model.mustache                  # Data model record
├── model-enum.mustache             # Enum type
├── exception.mustache              # Exception class
├── error.mustache                  # Manifesto Error model
├── field-error.mustache            # Field validation error
├── http-client.mustache            # HTTP client interface
├── http-request.mustache           # HTTP request builder
├── http-response.mustache          # HTTP response wrapper
├── auth.mustache                   # Authentication provider
├── request-builder.mustache        # Fluent request builder
├── pagination-cursor.mustache      # Cursor pagination helper
├── pagination-offset.mustache      # Offset pagination helper
└── README.mustache                 # Generated SDK readme
```

### Key Templates

#### api.mustache (API Client Class)

```java
package {{package}}.client;

import {{package}}.models.*;
import {{package}}.exceptions.*;
import org.acme.openapi.runtime.http.HttpClient;
import org.acme.openapi.runtime.auth.Authentication;
import org.acme.openapi.runtime.RequestBuilder;

import java.util.Objects;

/**
 * {{summary}}
 * {{description}}
 *
 * Base path: {{basePath}}
 *
 * @generated by OpenAPI SDK Generator
 */
public final class {{classname}} {

    private final HttpClient httpClient;
    private final String basePath;
    private final Authentication auth;

    public {{classname}}(HttpClient httpClient, String basePath, Authentication auth) {
        this.httpClient = Objects.requireNonNull(httpClient);
        this.basePath = Objects.requireNonNull(basePath);
        this.auth = auth;
    }

    {{#operations}}
    {{#operation}}
    /**
     * {{summary}}
     * {{notes}}
     *
     {{#allParams}}
     * @param {{paramName}} {{description}}
     {{/allParams}}
     * @return {{returnType}}
     * @throws ApiException if the API call fails
     */
    public {{returnType}} {{operationId}}({{#allParams}}{{dataType}} {{paramName}}{{^-last}}, {{/-last}}{{/allParams}}) throws ApiException {
        {{>api-sync}}
    }
    {{/operation}}
    {{/operations}}
}
```

#### model.mustache (Data Model Record)

```java
package {{package}}.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Objects;
{{#imports}}
import {{import}};
{{/imports}}

/**
 * {{description}}
 *
 * @generated by OpenAPI SDK Generator
 */
public record {{classname}}(
    {{#vars}}
    @JsonProperty("{{baseName}}")
    {{dataType}} {{name}}{{^-last}},{{/-last}}
    {{/vars}}
) {

    @JsonCreator
    public {{classname}} {
        {{#vars}}
        {{#required}}
        Objects.requireNonNull({{name}}, "{{name}} is required");
        {{/required}}
        {{/vars}}
    }

    {{#vars}}
    {{#description}}
    /**
     * {{description}}
     */
    {{/description}}
    {{/vars}}
}
```

#### exception.mustache (Typed Exception)

```java
package {{package}}.exceptions;

import org.acme.openapi.runtime.exceptions.ApiException;
import org.acme.openapi.runtime.exceptions.ErrorResponse;

/**
 * Exception thrown for {{httpStatusCode}} {{httpStatusReason}} responses.
 *
 * @generated by OpenAPI SDK Generator
 */
public class {{classname}} extends ApiException {

    public {{classname}}(ErrorResponse errorResponse) {
        super({{httpStatusCode}}, errorResponse);
    }

    public {{classname}}(String message) {
        super({{httpStatusCode}}, message);
    }

    public {{classname}}(String message, Throwable cause) {
        super({{httpStatusCode}}, message, cause);
    }
}
```

### Template Context Structure

```java
public record TemplateContext(
    // API metadata
    String packageName,
    String apiVersion,
    String basePath,

    // Generated classes
    List<ApiClass> apiClasses,
    List<ModelClass> models,
    List<ExceptionClass> exceptions,

    // Manifesto-specific
    ErrorSchema errorSchema,
    PaginationPattern paginationPattern,
    List<SecurityScheme> securitySchemes,

    // Configuration
    boolean generateAsync,
    boolean generateBuilders,
    String httpClientProvider
) {}
```

---

## Code Generation Pipeline

### Pipeline Stages

```java
package org.acme.openapi.generator;

/**
 * Multi-stage code generation pipeline.
 */
public final class GenerationPipeline {

    public static GenerationResult execute(OpenAPI spec, GeneratorConfig config) {

        // Stage 1: Parse and Validate
        OpenAPI validatedSpec = parseAndValidate(spec);

        // Stage 2: Build Code Model
        CodeModel codeModel = buildCodeModel(validatedSpec, config);

        // Stage 3: Analyze Patterns
        ManifestoPatterns patterns = analyzePatterns(validatedSpec);

        // Stage 4: Build Context
        TemplateContext context = buildContext(codeModel, patterns, config);

        // Stage 5: Generate Code
        List<GeneratedFile> files = generateCode(context, config);

        // Stage 6: Post-Process
        List<GeneratedFile> formatted = postProcess(files, config);

        // Stage 7: Write Files
        writeFiles(formatted, config.outputDirectory());

        return new GenerationResult(formatted, codeModel, patterns);
    }
}
```

### Stage Details

#### Stage 1: Parse and Validate

```java
private static OpenAPI parseAndValidate(OpenAPI spec) {
    // Already parsed by Swagger Parser in Maven plugin
    // Optional: Run light validation here

    if (spec.getInfo() == null) {
        throw new GenerationException("OpenAPI spec missing info object");
    }

    if (spec.getPaths() == null || spec.getPaths().isEmpty()) {
        throw new GenerationException("OpenAPI spec has no paths defined");
    }

    return spec;
}
```

#### Stage 2: Build Code Model

```java
private static CodeModel buildCodeModel(OpenAPI spec, GeneratorConfig config) {
    CodeModelBuilder builder = new CodeModelBuilder(config);

    // Extract API info
    ApiInfo info = builder.buildApiInfo(spec.getInfo());

    // Extract operations
    List<Operation> operations = spec.getPaths().entrySet().stream()
        .flatMap(entry -> builder.buildOperations(entry.getKey(), entry.getValue()))
        .toList();

    // Extract schemas
    List<Schema> schemas = spec.getComponents().getSchemas().entrySet().stream()
        .map(entry -> builder.buildSchema(entry.getKey(), entry.getValue()))
        .toList();

    // Extract security schemes
    List<SecurityScheme> securitySchemes = spec.getComponents()
        .getSecuritySchemes()
        .entrySet()
        .stream()
        .map(entry -> builder.buildSecurityScheme(entry.getKey(), entry.getValue()))
        .toList();

    return new CodeModel(info, operations, schemas, securitySchemes, null, null);
}
```

#### Stage 5: Generate Code

```java
private static List<GeneratedFile> generateCode(TemplateContext context,
                                                 GeneratorConfig config) {
    TemplateEngine engine = new TemplateEngine(config.templateDirectory());
    List<GeneratedFile> files = new ArrayList<>();

    // Generate API client classes
    for (ApiClass apiClass : context.apiClasses()) {
        String content = engine.render("api.mustache", apiClass);
        files.add(new GeneratedFile(
            apiClass.packagePath() + "/" + apiClass.className() + ".java",
            content
        ));
    }

    // Generate model classes
    for (ModelClass model : context.models()) {
        String content = engine.render("model.mustache", model);
        files.add(new GeneratedFile(
            model.packagePath() + "/" + model.className() + ".java",
            content
        ));
    }

    // Generate exception classes
    for (ExceptionClass exception : context.exceptions()) {
        String content = engine.render("exception.mustache", exception);
        files.add(new GeneratedFile(
            exception.packagePath() + "/" + exception.className() + ".java",
            content
        ));
    }

    // Generate HTTP client abstraction
    String httpClient = engine.render("http-client.mustache", context);
    files.add(new GeneratedFile("http/HttpClient.java", httpClient));

    return files;
}
```

#### Stage 6: Post-Process (Formatting)

```java
private static List<GeneratedFile> postProcess(List<GeneratedFile> files,
                                                GeneratorConfig config) {
    if (!config.formatCode()) {
        return files;
    }

    GoogleJavaFormat formatter = new GoogleJavaFormat();

    return files.stream()
        .map(file -> new GeneratedFile(
            file.path(),
            formatter.format(file.content())
        ))
        .toList();
}
```

---

## Maven Plugin Design

### Plugin Configuration

```xml
<plugin>
    <groupId>org.acme</groupId>
    <artifactId>openapi-sdk-generator-maven-plugin</artifactId>
    <version>1.0-SNAPSHOT</version>
    <executions>
        <execution>
            <id>generate-api-client</id>
            <goals>
                <goal>generate</goal>
            </goals>
            <configuration>
                <!-- Required -->
                <inputSpec>${project.basedir}/src/main/resources/api.yaml</inputSpec>
                <language>java</language>
                <outputDir>${project.build.directory}/generated-sources/openapi</outputDir>

                <!-- Package Configuration -->
                <groupId>com.example</groupId>
                <artifactId>my-api-client</artifactId>
                <version>1.0.0</version>
                <basePackage>com.example.api</basePackage>

                <!-- SDK Features -->
                <generateAsync>true</generateAsync>
                <generateBuilders>true</generateBuilders>
                <httpClient>java</httpClient> <!-- java | okhttp | apache | pluggable -->

                <!-- Manifesto Integration -->
                <useManifestoErrorHandling>true</useManifestoErrorHandling>
                <detectPaginationPatterns>true</detectPaginationPatterns>

                <!-- Code Quality -->
                <formatCode>true</formatCode>
                <addGeneratedAnnotation>true</addGeneratedAnnotation>

                <!-- Template Customization -->
                <templateDirectory>${project.basedir}/src/main/templates</templateDirectory>
            </configuration>
        </execution>
    </executions>
</plugin>
```

### GenerateMojo Implementation

```java
package org.acme.maven;

import org.acme.openapi.generator.SdkGenerator;
import org.acme.openapi.generator.config.GeneratorConfig;
import org.acme.openapi.parser.OpenApiParser;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugins.annotations.*;
import io.swagger.v3.oas.models.OpenAPI;

import java.io.File;
import java.nio.file.Path;

/**
 * Maven plugin for generating OpenAPI SDKs.
 */
@Mojo(
    name = "generate",
    defaultPhase = LifecyclePhase.GENERATE_SOURCES,
    requiresDependencyResolution = ResolutionScope.COMPILE
)
public class GenerateMojo extends AbstractMojo {

    @Parameter(required = true)
    private File inputSpec;

    @Parameter(defaultValue = "java")
    private String language;

    @Parameter(defaultValue = "${project.build.directory}/generated-sources/openapi")
    private File outputDir;

    @Parameter
    private String groupId;

    @Parameter
    private String artifactId;

    @Parameter
    private String version;

    @Parameter
    private String basePackage;

    @Parameter(defaultValue = "true")
    private boolean generateAsync;

    @Parameter(defaultValue = "true")
    private boolean generateBuilders;

    @Parameter(defaultValue = "java")
    private String httpClient;

    @Parameter(defaultValue = "true")
    private boolean useManifestoErrorHandling;

    @Parameter(defaultValue = "true")
    private boolean detectPaginationPatterns;

    @Parameter(defaultValue = "true")
    private boolean formatCode;

    @Parameter(defaultValue = "true")
    private boolean addGeneratedAnnotation;

    @Parameter
    private File templateDirectory;

    @Parameter(defaultValue = "${project}", readonly = true)
    private MavenProject project;

    @Override
    public void execute() throws MojoExecutionException {
        getLog().info("OpenAPI SDK Generator");
        getLog().info("Input spec: " + inputSpec.getAbsolutePath());
        getLog().info("Output dir: " + outputDir.getAbsolutePath());

        try {
            // 1. Parse OpenAPI spec
            getLog().info("Parsing OpenAPI specification...");
            OpenAPI spec = OpenApiParser.parse(inputSpec.getAbsolutePath());

            // 2. Build generator configuration
            GeneratorConfig config = buildConfig();

            // 3. Generate SDK
            getLog().info("Generating SDK...");
            SdkGenerator generator = new SdkGenerator(config);
            GenerationResult result = generator.generate(spec, outputDir.toPath());

            // 4. Add generated sources to project
            project.addCompileSourceRoot(outputDir.getAbsolutePath());

            // 5. Report results
            getLog().info("SDK generation complete!");
            getLog().info("Generated " + result.fileCount() + " files");
            getLog().info("  - " + result.apiClientCount() + " API clients");
            getLog().info("  - " + result.modelCount() + " models");
            getLog().info("  - " + result.exceptionCount() + " exceptions");

        } catch (Exception e) {
            throw new MojoExecutionException("SDK generation failed", e);
        }
    }

    private GeneratorConfig buildConfig() {
        return GeneratorConfig.builder()
            .language(language)
            .groupId(groupId != null ? groupId : project.getGroupId())
            .artifactId(artifactId != null ? artifactId : project.getArtifactId())
            .version(version != null ? version : project.getVersion())
            .basePackage(basePackage != null ? basePackage : deriveBasePackage())
            .generateAsync(generateAsync)
            .generateBuilders(generateBuilders)
            .httpClientProvider(httpClient)
            .useManifestoErrorHandling(useManifestoErrorHandling)
            .detectPaginationPatterns(detectPaginationPatterns)
            .formatCode(formatCode)
            .addGeneratedAnnotation(addGeneratedAnnotation)
            .templateDirectory(templateDirectory != null ? templateDirectory.toPath() : null)
            .outputDirectory(outputDir.toPath())
            .build();
    }

    private String deriveBasePackage() {
        return project.getGroupId() + ".api";
    }
}
```

---

## Generated SDK Architecture

### Example Generated SDK

For a `user-management-api.yaml` OpenAPI spec, the generator produces:

```
target/generated-sources/openapi/
└── com/example/api/
    ├── client/
    │   ├── UserApiClient.java           # Main API client
    │   └── ApiClientBuilder.java        # Fluent builder
    ├── models/
    │   ├── User.java                    # Record for User schema
    │   ├── CreateUserRequest.java       # Request DTO
    │   ├── UpdateUserRequest.java       # Request DTO
    │   └── UserRole.java                # Enum
    ├── exceptions/
    │   ├── ApiException.java            # Base exception
    │   ├── ValidationException.java     # 422 errors
    │   ├── AuthenticationException.java # 401 errors
    │   ├── AuthorizationException.java  # 403 errors
    │   ├── NotFoundException.java       # 404 errors
    │   └── RateLimitException.java      # 429 errors
    └── http/
        └── HttpClientProvider.java      # HTTP client factory
```

### Usage Example

```java
// User code consuming generated SDK
package com.example;

import com.example.api.client.UserApiClient;
import com.example.api.client.ApiClientBuilder;
import com.example.api.models.User;
import com.example.api.models.CreateUserRequest;
import com.example.api.exceptions.ValidationException;

import org.acme.openapi.runtime.auth.BearerAuth;

public class Example {

    public static void main(String[] args) {
        // Build API client
        UserApiClient client = new ApiClientBuilder()
            .basePath("https://api.example.com/v1")
            .authentication(new BearerAuth("your-token-here"))
            .httpClient("java")  // or "okhttp", "apache"
            .build();

        // Synchronous API call
        try {
            User user = client.getUserById("user-123");
            System.out.println("User: " + user.email());

        } catch (ValidationException e) {
            // Handle validation errors with field-level details
            e.getFieldErrors().forEach(fieldError ->
                System.err.println(fieldError.field() + ": " + fieldError.message())
            );
        }

        // Asynchronous API call
        client.getUserByIdAsync("user-456")
            .thenAccept(user -> System.out.println("User: " + user.email()))
            .exceptionally(throwable -> {
                System.err.println("Error: " + throwable.getMessage());
                return null;
            });

        // Fluent request building
        CreateUserRequest request = new CreateUserRequest(
            "alice@example.com",
            "Alice",
            "Smith",
            UserRole.USER
        );

        User createdUser = client.createUser(request);
        System.out.println("Created user: " + createdUser.id());
    }
}
```

### Generated API Client (Excerpt)

```java
// Generated by OpenAPI SDK Generator
package com.example.api.client;

import com.example.api.models.*;
import com.example.api.exceptions.*;
import org.acme.openapi.runtime.http.HttpClient;
import org.acme.openapi.runtime.http.HttpRequest;
import org.acme.openapi.runtime.http.HttpResponse;
import org.acme.openapi.runtime.auth.Authentication;
import org.acme.openapi.runtime.serialization.JsonSerializer;

import java.util.List;

@javax.annotation.processing.Generated(
    value = "org.acme.openapi.generator.SdkGenerator",
    date = "2025-01-24T10:00:00Z"
)
public final class UserApiClient {

    private final HttpClient httpClient;
    private final String basePath;
    private final Authentication auth;
    private final JsonSerializer serializer;

    UserApiClient(HttpClient httpClient, String basePath,
                  Authentication auth, JsonSerializer serializer) {
        this.httpClient = httpClient;
        this.basePath = basePath;
        this.auth = auth;
        this.serializer = serializer;
    }

    /**
     * Retrieve user by ID
     * Fetches detailed user information including profile, roles, and metadata.
     *
     * @param userId Unique user identifier (UUID v4)
     * @return User object
     * @throws NotFoundException if user not found
     * @throws AuthenticationException if authentication fails
     * @throws ApiException for other errors
     */
    public User getUserById(String userId) throws ApiException {
        HttpRequest request = HttpRequest.builder()
            .method("GET")
            .url(basePath + "/users/" + userId)
            .authentication(auth)
            .build();

        HttpResponse response = httpClient.execute(request);

        return switch (response.statusCode()) {
            case 200 -> serializer.deserialize(response.body(), User.class);
            case 404 -> throw new NotFoundException(parseError(response));
            case 401 -> throw new AuthenticationException(parseError(response));
            default -> throw new ApiException(response.statusCode(), parseError(response));
        };
    }

    /**
     * Create new user
     * Creates a new user account with the provided information.
     *
     * @param createUserRequest User creation data
     * @return Created User object with generated ID
     * @throws ValidationException if request validation fails
     * @throws ApiException for other errors
     */
    public User createUser(CreateUserRequest createUserRequest) throws ApiException {
        String requestBody = serializer.serialize(createUserRequest);

        HttpRequest request = HttpRequest.builder()
            .method("POST")
            .url(basePath + "/users")
            .authentication(auth)
            .header("Content-Type", "application/json")
            .body(requestBody)
            .build();

        HttpResponse response = httpClient.execute(request);

        return switch (response.statusCode()) {
            case 201 -> serializer.deserialize(response.body(), User.class);
            case 422 -> throw new ValidationException(parseError(response));
            default -> throw new ApiException(response.statusCode(), parseError(response));
        };
    }

    // Similar methods for updateUser, deleteUser, listUsers, etc.

    private ErrorResponse parseError(HttpResponse response) {
        try {
            return serializer.deserialize(response.body(), ErrorResponse.class);
        } catch (Exception e) {
            return new ErrorResponse(
                response.statusCode(),
                "API Error",
                response.body(),
                null,
                null
            );
        }
    }
}
```

---

## Implementation Phases

### Phase 1: Core Foundation (Weeks 1-3)

**Goal**: Build basic code generation engine with simple template support

**Deliverables**:
1. ✅ Maven module structure (`openapi-sdk-generator-core`, `openapi-sdk-runtime-java`)
2. ✅ Code model design and builder
3. ✅ Mustache template engine integration
4. ✅ Basic templates for:
   - Simple API client (sync only)
   - Model records
   - Basic exception handling
5. ✅ File writer with Google Java Format
6. ✅ Unit tests for core components

**Success Criteria**:
- Generate a working SDK from petstore OpenAPI spec
- Generated code compiles and passes Spotless formatting
- Basic CRUD operations work in generated client

**Test Approach**:
```java
@Test
void shouldGenerateWorkingSdkFromPetstore() {
    OpenAPI spec = OpenApiParser.parseResource("/fixtures/petstore-api.yaml");
    GeneratorConfig config = GeneratorConfig.builder()
        .language("java")
        .basePackage("com.example.petstore")
        .outputDirectory(tempDir)
        .build();

    SdkGenerator generator = new SdkGenerator(config);
    GenerationResult result = generator.generate(spec, tempDir);

    // Verify generated files exist
    assertThat(result.files()).hasSize(expectedFileCount);

    // Verify generated code compiles
    CompilationResult compilation = compile(result.files());
    assertThat(compilation.success()).isTrue();
}
```

---

### Phase 2: Manifesto Integration (Weeks 4-5)

**Goal**: Add manifesto-aware pattern detection and specialized code generation

**Deliverables**:
1. ✅ ManifestoAnalyzer with pattern detectors:
   - ErrorSchemaDetector
   - PaginationDetector
   - AuthSchemeAnalyzer
2. ✅ Enhanced templates:
   - Typed exception generation based on error responses
   - Pagination helpers (cursor vs offset)
   - Auth provider integration
3. ✅ ErrorResponse model matching manifesto schema
4. ✅ Field-level validation error handling

**Success Criteria**:
- Correctly detect manifesto Error schema from OpenAPI spec
- Generate ValidationException with field errors support
- Generate pagination helpers when cursor/offset params detected
- Integration tests with manifesto-compliant specs

**Test Approach**:
```java
@Test
void shouldDetectManifestoErrorSchema() {
    OpenAPI spec = loadSpec("manifesto-compliant-api.yaml");
    ManifestoPatterns patterns = ManifestoAnalyzer.analyze(spec);

    assertThat(patterns.errorSchema().isManifestoCompliant()).isTrue();
    assertThat(patterns.errorSchema().hasFieldErrors()).isTrue();
}

@Test
void shouldGenerateTypedExceptions() {
    // ... generate SDK

    // Verify ValidationException has field error support
    Class<?> exceptionClass = loadClass("com.example.api.exceptions.ValidationException");
    Method getFieldErrors = exceptionClass.getMethod("getFieldErrors");
    assertThat(getFieldErrors.getReturnType()).isEqualTo(List.class);
}
```

---

### Phase 3: HTTP Client Abstraction (Week 6)

**Goal**: Pluggable HTTP client layer supporting multiple implementations

**Deliverables**:
1. ✅ Runtime module (`openapi-sdk-runtime-java`) with:
   - HttpClient interface
   - HttpRequest/HttpResponse abstractions
   - HttpClientProvider SPI
2. ✅ Implementations:
   - JavaHttpClientProvider (Java 11+ HttpClient)
   - OkHttpClientProvider (optional dependency)
   - ApacheHttpClientProvider (optional dependency)
3. ✅ Template updates to use abstraction
4. ✅ Configuration option for client selection

**Success Criteria**:
- Generated SDKs work with any HTTP client implementation
- Users can provide custom HttpClient implementations
- Zero required external dependencies (Java HttpClient default)

**Test Approach**:
```java
@Test
void shouldSupportPluggableHttpClient() {
    UserApiClient client = new ApiClientBuilder()
        .basePath("https://api.example.com")
        .httpClient(new CustomHttpClient())
        .build();

    User user = client.getUserById("123");
    assertThat(user).isNotNull();
}
```

---

### ⏭️ Phase 4: Async Support (Skipped)

**Decision**: Skipped async support for MVP to focus on core SDK generation functionality.

**Rationale**:
- Synchronous operations cover primary use cases
- Async can be added later if needed
- Reduces complexity and implementation time
- Users can wrap sync calls in their own async patterns if needed

---

### ⏭️ Phase 5: Maven Plugin (Skipped)

**Decision**: Reusing existing `openapi-generator-maven-plugin` instead of building standalone plugin.

**Rationale**:
- OpenAPI Generator Maven plugin already provides all build integration features
- Our custom generator (`ManifestoJavaGenerator`) extends `AbstractJavaCodegen`
- Users configure with standard `openapi-generator-maven-plugin` + our generator class
- No need to reinvent Maven plugin infrastructure

**Usage Example**:
```xml
<plugin>
    <groupId>org.openapitools</groupId>
    <artifactId>openapi-generator-maven-plugin</artifactId>
    <version>7.10.0</version>
    <executions>
        <execution>
            <goals>
                <goal>generate</goal>
            </goals>
            <configuration>
                <inputSpec>${project.basedir}/src/main/resources/api.yaml</inputSpec>
                <generatorName>manifesto-java</generatorName>
                <output>${project.build.directory}/generated-sources/openapi</output>
            </configuration>
        </execution>
    </executions>
    <dependencies>
        <dependency>
            <groupId>org.acme</groupId>
            <artifactId>openapi-sdk-generator-core</artifactId>
            <version>1.0-SNAPSHOT</version>
        </dependency>
    </dependencies>
</plugin>
```

---

### Phase 4: Advanced Features & Polish (Weeks 7-8)

**Goal**: Request builders, authentication, documentation, examples

**Deliverables**:
1. ✅ Fluent request builder pattern
2. ✅ Authentication providers (Bearer, API Key, OAuth2)
3. ✅ Complete JavaDoc in generated code
4. ✅ Generated SDK README.md
5. ✅ Comprehensive examples project
6. ✅ Performance optimization (parallel template rendering)
7. ✅ Complete test coverage (>85%)

**Success Criteria**:
- Generated SDKs have professional documentation
- Examples demonstrate all features
- Performance benchmarks show acceptable generation times
- No critical bugs in issue tracker

**Example Feature**:
```java
// Fluent request builder
User user = client.getUserById()
    .userId("123")
    .includeDeleted(true)
    .withTimeout(Duration.ofSeconds(5))
    .execute();
```

---

## Testing Strategy

### Testing Pyramid

```
                    ╱╲
                   ╱  ╲
                  ╱ E2E╲          - Full SDK generation + compilation + execution
                 ╱──────╲         - OpenAPI spec → Working SDK
                ╱        ╲
               ╱Integration╲      - Component integration tests
              ╱────────────╲     - Template rendering + file writing
             ╱              ╲
            ╱  Unit Tests    ╲   - Individual component tests
           ╱──────────────────╲  - CodeModelBuilder, ManifestoAnalyzer, etc.
          ╱____________________╲
```

### Test Categories

#### 1. Unit Tests (Fast, Isolated)

```java
// Example: CodeModelBuilder tests
class CodeModelBuilderTest implements WithAssertions {

    @Test
    void shouldBuildOperationFromPathItem() {
        PathItem pathItem = createPathItem("/users/{userId}", "GET");

        Operation operation = CodeModelBuilder.buildOperation("/users/{userId}", pathItem);

        assertThat(operation.httpMethod()).isEqualTo("GET");
        assertThat(operation.path()).isEqualTo("/users/{userId}");
        assertThat(operation.parameters()).hasSize(1);
    }

    @Test
    void shouldMapOpenApiTypesToJavaTypes() {
        Schema stringSchema = new Schema().type("string").format("date-time");

        String javaType = JavaTypeMapper.mapType(stringSchema);

        assertThat(javaType).isEqualTo("java.time.OffsetDateTime");
    }
}
```

#### 2. Integration Tests (Template Rendering)

```java
// Example: Template rendering tests
class TemplateEngineIT implements WithAssertions {

    @Test
    void shouldRenderApiClientFromTemplate() {
        TemplateContext context = buildTestContext();
        TemplateEngine engine = new TemplateEngine();

        String generatedCode = engine.render("api.mustache", context);

        assertThat(generatedCode).contains("public final class UserApiClient");
        assertThat(generatedCode).contains("public User getUserById(String userId)");
    }

    @Test
    void shouldRenderModelRecordFromTemplate() {
        Schema userSchema = buildUserSchema();
        TemplateEngine engine = new TemplateEngine();

        String generatedCode = engine.render("model.mustache", userSchema);

        assertThat(generatedCode).contains("public record User(");
        assertThat(generatedCode).contains("@JsonProperty(\"email\")");
    }
}
```

#### 3. E2E Tests (Full Generation + Compilation)

```java
// Example: End-to-end generation tests
class SdkGeneratorE2EIT implements WithAssertions {

    @TempDir
    Path tempDir;

    @Test
    void shouldGenerateWorkingSdkFromPetstoreSpec() throws Exception {
        // Load OpenAPI spec
        OpenAPI spec = OpenApiParser.parseResource("/fixtures/petstore-api.yaml");

        // Configure generator
        GeneratorConfig config = GeneratorConfig.builder()
            .language("java")
            .basePackage("com.example.petstore")
            .outputDirectory(tempDir)
            .generateAsync(true)
            .build();

        // Generate SDK
        SdkGenerator generator = new SdkGenerator(config);
        GenerationResult result = generator.generate(spec, tempDir);

        // Verify files generated
        assertThat(result.files()).hasSizeGreaterThan(5);
        assertThat(tempDir.resolve("com/example/petstore/client/PetApiClient.java"))
            .exists();

        // Compile generated code
        CompilationResult compilation = JavaCompiler.compile(
            result.files(),
            tempDir
        );
        assertThat(compilation.success()).isTrue();
        assertThat(compilation.errors()).isEmpty();

        // Instantiate generated class via reflection
        ClassLoader classLoader = compilation.classLoader();
        Class<?> apiClientClass = classLoader.loadClass("com.example.petstore.client.PetApiClient");
        assertThat(apiClientClass).isNotNull();

        // Verify public methods exist
        Method getUserById = apiClientClass.getMethod("getPetById", Long.class);
        assertThat(getUserById.getReturnType().getSimpleName()).isEqualTo("Pet");
    }

    @Test
    void shouldGenerateManifestoCompliantErrorHandling() throws Exception {
        OpenAPI spec = OpenApiParser.parseResource("/fixtures/manifesto-api.yaml");

        // ... generate SDK

        // Verify ValidationException exists with field errors
        Class<?> validationException = classLoader.loadClass(
            "com.example.api.exceptions.ValidationException"
        );
        Method getFieldErrors = validationException.getMethod("getFieldErrors");
        assertThat(getFieldErrors.getReturnType()).isEqualTo(List.class);
    }
}
```

#### 4. Property-Based Tests (jqwik)

```java
// Example: Fuzz testing with random OpenAPI specs
class SdkGeneratorPropertyTest {

    @Property
    void shouldHandleAnyValidOpenApiSpec(@ForAll("openApiSpecs") OpenAPI spec) {
        GeneratorConfig config = defaultConfig();
        SdkGenerator generator = new SdkGenerator(config);

        assertThatCode(() -> generator.generate(spec, tempDir))
            .doesNotThrowAnyException();
    }

    @Provide
    Arbitrary<OpenAPI> openApiSpecs() {
        return Arbitraries.of(
            loadSpec("petstore.yaml"),
            loadSpec("user-api.yaml"),
            loadSpec("minimal-api.yaml")
        );
    }
}
```

#### 5. Maven Plugin Integration Tests

```java
// Example: Maven plugin execution test
class GenerateMojoIT implements WithAssertions {

    @Test
    void shouldGenerateSdkDuringMavenBuild(@TempDir Path projectDir) throws Exception {
        // Setup test Maven project
        setupTestProject(projectDir);

        // Execute Maven with plugin
        MavenExecutionResult result = MavenRunner.execute(
            projectDir,
            "clean", "generate-sources"
        );

        // Verify success
        assertThat(result.exitCode()).isEqualTo(0);
        assertThat(projectDir.resolve("target/generated-sources/openapi"))
            .exists()
            .isDirectory();

        // Verify compilation includes generated sources
        result = MavenRunner.execute(projectDir, "compile");
        assertThat(result.exitCode()).isEqualTo(0);
    }
}
```

### Test Fixtures

```
src/test/resources/
├── fixtures/
│   ├── petstore-api.yaml                # Complete realistic spec
│   ├── minimal-api.yaml                 # Minimal valid spec
│   ├── manifesto-compliant-api.yaml     # Manifesto error schema
│   ├── cursor-pagination-api.yaml       # Cursor pagination
│   ├── oauth2-api.yaml                  # OAuth2 security
│   └── edge-cases-api.yaml              # Edge cases
├── expected/
│   └── java/
│       ├── PetApiClient.java            # Expected generated output
│       └── Pet.java
└── templates/
    └── custom/                          # Custom template tests
        └── api.mustache
```

---

## Open Questions & Decisions

### Questions for Incremental Clarification

1. **Java Version Features**
   - Should we leverage Java 25 preview features (pattern matching in switch, records)?
   - Or stay conservative with Java 17 LTS features for broader compatibility?
   - **Recommendation**: Use Java 25 features since validation framework already uses them

2. **Dependency Management**
   - Should runtime library (`openapi-sdk-runtime-java`) be a required dependency?
   - Or inline all runtime code into generated SDK (zero-dependency approach)?
   - **Recommendation**: Separate runtime library for maintainability and updates

3. **Generated Code Style**
   - Use records for all models (immutable by default)?
   - Or provide configuration for POJO generation with getters/setters?
   - **Recommendation**: Records only (manifesto philosophy: modern Java idioms)

4. **Error Handling Strategy**
   - Generate one exception per HTTP status code (ValidationException, etc.)?
   - Or generate exceptions per OpenAPI operation response?
   - **Recommendation**: Status code-based exceptions (more reusable, manifesto-aligned)

5. **Pagination API Design**
   - Auto-detect pagination and generate helper methods?
   - Or require explicit configuration for pagination support?
   - **Recommendation**: Auto-detect from manifesto patterns

6. **Template Customization**
   - Allow users to override default templates?
   - Support template inheritance or composition?
   - **Recommendation**: Yes, follow OpenAPI Generator pattern with `templateDirectory` config

7. **Backward Compatibility**
   - Version generated SDK artifacts independently from generator?
   - Track breaking changes in generated API surface?
   - **Recommendation**: Yes, use semantic versioning for both

8. **Performance Optimization**
   - Cache parsed OpenAPI specs between builds?
   - Parallel template rendering for large specs?
   - **Recommendation**: Implement in Phase 6 based on benchmarks

### Decisions Made (From Discovery)

✅ **Target Language**: Java only for MVP
✅ **Integration**: Separate from validation (users decide when to validate)
✅ **Approach**: Template-based with Mustache
✅ **Interface**: Maven plugin
✅ **HTTP Client**: Pluggable/configurable
✅ **Async Support**: Both sync and async methods
✅ **Error Handling**: Generate typed exceptions
✅ **Features**: Request builders, serialization, auth, errors

---

## Next Steps

### Immediate Actions

1. **Review & Approve Plan**: Review this document, provide feedback, approve approach
2. **Setup Module Structure**: Create Maven modules (`openapi-sdk-generator-core`, `openapi-sdk-runtime-java`, `openapi-sdk-generator-maven-plugin`)
3. **Implement Phase 1**: Core foundation (weeks 1-3)
   - Code model design
   - Template engine integration
   - Basic code generation pipeline
   - Initial templates (API client, models)

### Success Metrics

- **Code Quality**: >85% test coverage, passes Spotless formatting
- **Usability**: Generate working SDK from any valid OpenAPI 3.x spec
- **Performance**: Generate SDK with 50 operations in <10 seconds
- **Completeness**: Support all manifesto patterns (error schema, pagination, auth)

---

## Resources & References

### Research Sources

1. **OpenAPI Generator**: [github.com/OpenAPITools/openapi-generator](https://github.com/OpenAPITools/openapi-generator)
2. **Microsoft Kiota**: [learn.microsoft.com/en-us/openapi/kiota/](https://learn.microsoft.com/en-us/openapi/kiota/)
3. **Swagger Parser**: [github.com/swagger-api/swagger-parser](https://github.com/swagger-api/swagger-parser)
4. **Mustache Templates**: [github.com/spullara/mustache.java](https://github.com/spullara/mustache.java)
5. **OpenAPI Best Practices**: [learn.openapis.org/best-practices](https://learn.openapis.org/best-practices)

### Internal Documentation

- [OPENAPI-STANDARDS-MANIFESTO.md](../../OPENAPI-STANDARDS-MANIFESTO.md) - OpenAPI design standards and principles
- [docs/RULES.md](../RULES.md) - Complete catalog of implemented validation rules
- [docs/design/junit5-extension.md](junit5-extension.md) - Validation framework & JUnit extension design
- [docs/design/result-type.md](result-type.md) - Sealed `Result<T>` error-handling architecture
- Existing codebase: `openapi-standards-core/` - Current validation implementation

---

## Implementation Progress Tracker

**Current Status**: Phase 2 - Manifesto Integration (Design Complete)
**Last Updated**: 2025-01-24
**Next Session Priority**: Module Structure Setup

### Session Context Recovery Checklist

When resuming work, review these in order:

1. ✅ **Read this section** to understand current progress
2. ✅ **Check "Current Sprint"** for active work items
3. ✅ **Review "Key Decisions Made"** for context
4. ✅ **Scan "Blockers & Questions"** for pending issues
5. ✅ **Read "Last Session Summary"** for continuity

---

### Week 1: Foundation (Days 1-5)

#### Day 1-2: Module Structure Setup (0/6 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 4-6 hours
**Dependencies**: None

- [ ] **1.1** Create `openapi-sdk-generator-core` module directory structure
  ```bash
  cd /Users/cchacin/Git/claude-ideas/api-sdks
  mkdir -p openapi-sdk-generator-core/src/main/java/org/acme/openapi/generator/{analyzer,builder,config,engine,lang/java,model,util}
  mkdir -p openapi-sdk-generator-core/src/main/resources/templates/java
  mkdir -p openapi-sdk-generator-core/src/test/java/org/acme/openapi/generator/{analyzer,builder,engine,lang/java}
  mkdir -p openapi-sdk-generator-core/src/test/resources/{fixtures,expected/java}
  ```

- [ ] **1.2** Create `openapi-sdk-runtime-java` module directory structure
  ```bash
  mkdir -p openapi-sdk-runtime-java/src/main/java/org/acme/openapi/runtime/{auth,exceptions,http,serialization}
  mkdir -p openapi-sdk-runtime-java/src/test/java/org/acme/openapi/runtime/{auth,http}
  ```

- [ ] **1.3** Create `openapi-sdk-generator-maven-plugin` module directory structure
  ```bash
  mkdir -p openapi-sdk-generator-maven-plugin/src/main/java/org/acme/maven
  mkdir -p openapi-sdk-generator-maven-plugin/src/test/java/org/acme/maven
  mkdir -p openapi-sdk-generator-maven-plugin/src/main/resources/META-INF/maven
  ```

- [ ] **1.4** Update parent `pom.xml` to add new modules
  ```xml
  <modules>
    <module>openapi-standards-core</module>
    <module>openapi-standards-examples</module>
    <module>openapi-sdk-generator-core</module>
    <module>openapi-sdk-runtime-java</module>
    <module>openapi-sdk-generator-maven-plugin</module>
  </modules>
  ```

- [ ] **1.5** Create `openapi-sdk-generator-core/pom.xml` with dependencies
  - Dependencies: swagger-parser (2.1.20), mustache (0.9.14), google-java-format (1.24.0)
  - Parent: `org.acme:api-sdks:1.0-SNAPSHOT`
  - Java version: 25 with preview features

- [ ] **1.6** Create `openapi-sdk-runtime-java/pom.xml` with dependencies
  - Dependencies: jackson-databind (2.18.3), Optional: okhttp, apache-httpclient
  - Zero required external dependencies (Java HttpClient only)

**Validation**: Run `./mvnw clean compile` - should succeed with new modules

---

#### Day 3-4: ManifestoAnalyzer Foundation (0/8 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 6-8 hours
**Dependencies**: 1.1, 1.5 (module structure)

- [ ] **2.1** Create result record types in `model/` package
  ```java
  // File: openapi-sdk-generator-core/src/main/java/org/acme/openapi/generator/model/ManifestoPatterns.java
  public record ManifestoPatterns(
      ErrorSchema errorSchema,
      PaginationPattern paginationPattern,
      AuthSchemePattern authSchemes,
      VersioningPattern versioning,
      UriConventions uriConventions,
      ResourceNamingPatterns resourceNaming,
      RateLimitPattern rateLimitPattern,
      ETagPattern etagPattern,
      DocumentationQuality documentationQuality
  ) {}
  ```

- [ ] **2.2** Create `ManifestoAnalyzer.java` orchestrator class
  ```java
  // File: openapi-sdk-generator-core/src/main/java/org/acme/openapi/generator/analyzer/ManifestoAnalyzer.java
  public static ManifestoPatterns analyze(OpenAPI spec) { ... }
  ```

- [ ] **2.3** Implement `ErrorSchemaDetector.java` (Manifesto Section 4.1)
  - Check for `Error` schema in components/schemas
  - Validate required fields: status, title, detail
  - Check for optional `errors` array (field-level validation)
  - Return `ErrorSchema` with compliance status

- [ ] **2.4** Write tests for `ErrorSchemaDetector`
  ```java
  // File: openapi-sdk-generator-core/src/test/java/org/acme/openapi/generator/analyzer/ErrorSchemaDetectorTest.java
  @Test void shouldDetectManifestoErrorSchema()
  @Test void shouldDetectNonCompliantErrorSchema()
  @Test void shouldHandleMissingErrorSchema()
  ```

- [ ] **2.5** Implement `PaginationDetector.java` (Manifesto Section 5)
  - Scan operations for `cursor` parameter → cursor pagination
  - Scan operations for `offset` + `limit` parameters → offset pagination
  - Return `PaginationPattern` (CURSOR, OFFSET, or NONE)

- [ ] **2.6** Write tests for `PaginationDetector`
  ```java
  @Test void shouldDetectCursorPagination()
  @Test void shouldDetectOffsetPagination()
  @Test void shouldDetectNoPagination()
  ```

- [ ] **2.7** Implement `VersioningDetector.java` (Manifesto Section 1.3)
  - Check if paths start with `/v{number}/`
  - Extract version format (v1, v2, v2.1, etc.)
  - Return `VersioningPattern` with detected version

- [ ] **2.8** Write tests for `VersioningDetector`

**Validation**: Run `./mvnw test -pl openapi-sdk-generator-core` - 9+ tests should pass

---

#### Day 5: Test Fixtures & Integration (0/4 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 3-4 hours
**Dependencies**: 2.1-2.8

- [ ] **3.1** Create test fixture: `src/test/resources/fixtures/manifesto-compliant-api.yaml`
  - Include Error schema with required fields
  - Include cursor pagination on list operation
  - Include /v1/ versioning in paths

- [ ] **3.2** Create test fixture: `src/test/resources/fixtures/petstore-api.yaml`
  - Use official Swagger Petstore 3.0 spec
  - Good baseline for basic generation

- [ ] **3.3** Write integration test for `ManifestoAnalyzer`
  ```java
  @Test
  void shouldAnalyzeManifestoCompliantSpec() {
      OpenAPI spec = loadFixture("manifesto-compliant-api.yaml");
      ManifestoPatterns patterns = ManifestoAnalyzer.analyze(spec);

      assertThat(patterns.errorSchema().isManifestoCompliant()).isTrue();
      assertThat(patterns.paginationPattern()).isEqualTo(CURSOR);
      assertThat(patterns.versioning().hasVersion()).isTrue();
  }
  ```

- [ ] **3.4** Run full test suite and fix any issues
  ```bash
  ./mvnw clean test -pl openapi-sdk-generator-core
  ```

**Validation**: All tests pass, code coverage >80% for implemented detectors

---

### Week 2: Runtime Library (Days 6-10)

#### Day 6-7: HTTP Abstractions (0/6 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 6-8 hours
**Dependencies**: 1.2, 1.6 (runtime module structure)

- [ ] **4.1** Implement `HttpHeaders.java` (simple Map wrapper)
  ```java
  // File: openapi-sdk-runtime-java/src/main/java/org/acme/openapi/runtime/http/HttpHeaders.java
  public class HttpHeaders {
      private final Map<String, String> headers;
      public Optional<String> get(String name);
      public void put(String name, String value);
  }
  ```

- [ ] **4.2** Create `HttpRequest.java` record
  ```java
  public record HttpRequest(
      String method,
      String url,
      HttpHeaders headers,
      String body
  ) {}
  ```

- [ ] **4.3** Create `HttpResponse.java` record with manifesto methods
  ```java
  public record HttpResponse(
      int statusCode,
      String body,
      HttpHeaders headers
  ) {
      public Optional<RateLimitInfo> getRateLimitInfo();
      public Optional<ETag> getETag();
      public Optional<String> getLocation();
  }
  ```

- [ ] **4.4** Create `HttpClient.java` interface
  ```java
  public interface HttpClient {
      HttpResponse execute(HttpRequest request);
  }
  ```

- [ ] **4.5** Implement `JavaHttpClientProvider.java` (Java 11+ HttpClient)
  - Basic implementation using `java.net.http.HttpClient`
  - Handle sync and async execution

- [ ] **4.6** Write tests for HTTP abstractions
  ```java
  @Test void shouldCreateHttpRequest()
  @Test void shouldExtractHeaders()
  @Test void shouldExecuteRequest() // Mock HttpClient
  ```

**Validation**: HTTP request/response flow works with mock client

---

#### Day 8: Manifesto-Aware Classes (0/5 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 4-6 hours
**Dependencies**: 4.1-4.3 (HTTP abstractions)

- [ ] **5.1** Implement `RateLimitInfo.java` record (Manifesto Section 10.1)
  ```java
  public record RateLimitInfo(int limit, int remaining, Instant resetTime) {
      public static Optional<RateLimitInfo> fromHeaders(HttpHeaders headers);
      public double remainingPercentage();
      public boolean isExhausted();
      public boolean isNearExhaustion();
  }
  ```

- [ ] **5.2** Implement `ETag.java` record (Manifesto Section 8.1)
  ```java
  public record ETag(String value) {
      public boolean isWeak();
      public boolean isStrong();
      public String unquoted();
  }
  ```

- [ ] **5.3** Implement `CreationResult.java` record (Manifesto Section 2.2)
  ```java
  public record CreationResult<T>(
      T resource,
      Optional<String> location,
      Optional<ETag> etag
  ) {
      public static <T> CreationResult<T> fromResponse(T resource, HttpResponse response);
  }
  ```

- [ ] **5.4** Implement `RequestBuilder.java` with ETag support
  ```java
  public final class RequestBuilder {
      public RequestBuilder ifMatch(ETag etag);
      public RequestBuilder ifNoneMatch(ETag etag);
      public RequestBuilder ifNoneMatchAny();
      public HttpRequest build();
  }
  ```

- [ ] **5.5** Write comprehensive tests for manifesto classes
  ```java
  @Test void shouldParseRateLimitHeaders()
  @Test void shouldCalculateRemainingPercentage()
  @Test void shouldDetectWeakETag()
  @Test void shouldExtractLocationFromResponse()
  @Test void shouldBuildConditionalRequest()
  ```

**Validation**: All manifesto-aware classes work correctly with headers

---

#### Day 9-10: Exception Hierarchy (0/6 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 4-6 hours
**Dependencies**: 4.3, 5.1 (HttpResponse, RateLimitInfo)

- [ ] **6.1** Create `ErrorResponse.java` record (Manifesto Section 4.1)
  ```java
  // File: openapi-sdk-runtime-java/src/main/java/org/acme/openapi/runtime/exceptions/ErrorResponse.java
  public record ErrorResponse(
      int status,
      String title,
      String detail,
      String instance,
      List<FieldError> errors
  ) {}
  ```

- [ ] **6.2** Create `FieldError.java` record
  ```java
  public record FieldError(
      String field,
      String message,
      String code
  ) {}
  ```

- [ ] **6.3** Implement `ApiException.java` base class
  ```java
  public class ApiException extends RuntimeException {
      private final int statusCode;
      private final ErrorResponse errorResponse;

      public ApiException(int statusCode, ErrorResponse errorResponse);
      public ApiException(int statusCode, String message);
  }
  ```

- [ ] **6.4** Implement `ValidationException.java` (422 errors)
  ```java
  public class ValidationException extends ApiException {
      public List<FieldError> getFieldErrors() {
          return errorResponse != null ? errorResponse.errors() : List.of();
      }
  }
  ```

- [ ] **6.5** Implement `RateLimitExceededException.java` (429 errors)
  ```java
  public class RateLimitExceededException extends ApiException {
      private final Optional<RateLimitInfo> rateLimitInfo;
      private final Optional<Duration> retryAfter;

      public Instant calculateRetryTime();
  }
  ```

- [ ] **6.6** Implement other typed exceptions
  - `AuthenticationException` (401)
  - `AuthorizationException` (403)
  - `NotFoundException` (404)
  - `ConflictException` (409)

**Validation**: Exception hierarchy matches manifesto error structure

---

### Week 3: Code Model & Templates (Days 11-15)

#### Day 11-13: CodeModelBuilder (0/8 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 8-12 hours
**Dependencies**: 2.1-2.8 (ManifestoAnalyzer foundation)

- [ ] **7.1** Create `CodeModel.java` record
  ```java
  // File: openapi-sdk-generator-core/src/main/java/org/acme/openapi/generator/model/CodeModel.java
  public record CodeModel(
      ApiInfo info,
      List<Operation> operations,
      List<Schema> schemas,
      List<SecurityScheme> securitySchemes,
      ErrorSchema errorSchema,
      PaginationPattern paginationPattern
  ) {}
  ```

- [ ] **7.2** Create `Operation.java` record
  ```java
  public record Operation(
      String operationId,
      String httpMethod,
      String path,
      String tag,
      String summary,
      String description,
      List<Parameter> parameters,
      RequestBody requestBody,
      Response successResponse,
      List<Response> errorResponses,
      List<String> securityRequirements,
      boolean deprecated
  ) {
      public String methodName(); // Java method name from operationId
      public boolean hasRequestBody();
  }
  ```

- [ ] **7.3** Create `Schema.java` record
  ```java
  public record Schema(
      String name,
      String description,
      SchemaType type,
      List<Property> properties,
      List<String> required,
      Schema baseSchema  // For allOf inheritance
  ) {
      public String className(); // Java class name
      public boolean isComplexObject();
  }
  ```

- [ ] **7.4** Implement `CodeModelBuilder.java` - operations
  ```java
  private static List<Operation> buildOperations(Paths paths) {
      // Iterate all paths
      // For each HTTP method (get, post, put, patch, delete)
      // Extract operationId, parameters, requestBody, responses
      // Build Operation records
  }
  ```

- [ ] **7.5** Implement `CodeModelBuilder.java` - schemas
  ```java
  private static List<Schema> buildSchemas(Map<String, io.swagger.v3.oas.models.media.Schema> schemas) {
      // Iterate components/schemas
      // Extract properties, required fields, types
      // Handle allOf composition (inheritance)
      // Build Schema records
  }
  ```

- [ ] **7.6** Implement `JavaTypeMapper.java` (OpenAPI → Java types)
  ```java
  public static String mapType(io.swagger.v3.oas.models.media.Schema schema) {
      return switch (schema.getType()) {
          case "string" -> mapStringType(schema); // date → LocalDate, uuid → UUID
          case "integer" -> mapIntegerType(schema); // int32 → Integer, int64 → Long
          case "number" -> mapNumberType(schema); // float → Float, double → Double
          case "boolean" -> "Boolean";
          case "array" -> mapArrayType(schema); // List<T>
          case "object" -> mapObjectType(schema); // Handle $ref, additionalProperties
          default -> "Object";
      };
  }
  ```

- [ ] **7.7** Write tests for CodeModelBuilder
  ```java
  @Test void shouldBuildOperationsFromPaths()
  @Test void shouldBuildSchemasFromComponents()
  @Test void shouldHandleAllOfInheritance()
  @Test void shouldMapOpenApiTypesToJavaTypes()
  ```

- [ ] **7.8** Integration test: petstore.yaml → CodeModel
  ```java
  @Test
  void shouldBuildCodeModelFromPetstore() {
      OpenAPI spec = loadFixture("petstore-api.yaml");
      CodeModel model = CodeModelBuilder.build(spec, config);

      assertThat(model.operations()).hasSizeGreaterThan(5);
      assertThat(model.schemas()).contains("Pet", "User", "Order");
  }
  ```

**Validation**: CodeModelBuilder can parse petstore.yaml successfully

---

#### Day 14: Template Engine (0/5 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 4-6 hours
**Dependencies**: 7.1-7.8 (CodeModel complete)

- [ ] **8.1** Implement `TemplateEngine.java` (Mustache wrapper)
  ```java
  // File: openapi-sdk-generator-core/src/main/java/org/acme/openapi/generator/engine/TemplateEngine.java
  public class TemplateEngine {
      private final MustacheFactory mustacheFactory;

      public TemplateEngine(Path templateDirectory) {
          this.mustacheFactory = new DefaultMustacheFactory(templateDirectory.toFile());
      }

      public String render(String templateName, Object context) {
          Mustache mustache = mustacheFactory.compile(templateName);
          StringWriter writer = new StringWriter();
          mustache.execute(writer, context);
          return writer.toString();
      }
  }
  ```

- [ ] **8.2** Create `model.mustache` template (simplest first)
  ```mustache
  {{! File: openapi-sdk-generator-core/src/main/resources/templates/java/model.mustache }}
  package {{package}}.models;

  import com.fasterxml.jackson.annotation.JsonProperty;
  import java.util.Objects;

  /**
   * {{description}}
   *
   * @generated by OpenAPI SDK Generator
   */
  public record {{classname}}(
      {{#vars}}
      @JsonProperty("{{baseName}}")
      {{dataType}} {{name}}{{^-last}},{{/-last}}
      {{/vars}}
  ) {
      public {{classname}} {
          {{#vars}}
          {{#required}}
          Objects.requireNonNull({{name}}, "{{name}} is required");
          {{/required}}
          {{/vars}}
      }
  }
  ```

- [ ] **8.3** Implement `TemplateContextBuilder.java`
  ```java
  public class TemplateContextBuilder {
      public static Map<String, Object> buildModelContext(Schema schema, GeneratorConfig config) {
          // Transform Schema record → Map for Mustache
          // package, classname, description, vars, etc.
      }
  }
  ```

- [ ] **8.4** Write template rendering tests
  ```java
  @Test
  void shouldRenderModelFromTemplate() {
      Schema userSchema = createUserSchema();
      Map<String, Object> context = TemplateContextBuilder.buildModelContext(userSchema, config);

      String generatedCode = templateEngine.render("model.mustache", context);

      assertThat(generatedCode).contains("public record User(");
      assertThat(generatedCode).contains("@JsonProperty(\"email\")");
  }
  ```

- [ ] **8.5** Implement `FileWriter.java` with Google Java Format
  ```java
  public class FileWriter {
      public static void write(List<GeneratedFile> files, Path outputDir) {
          // For each file:
          // 1. Create parent directories
          // 2. Format with GoogleJavaFormat
          // 3. Write to outputDir
      }
  }
  ```

**Validation**: Template engine generates valid Java record from Schema

---

#### Day 15: First End-to-End Test (0/4 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 3-4 hours
**Dependencies**: 7.1-8.5 (CodeModel + Templates)

- [ ] **9.1** Create `SdkGenerator.java` orchestrator
  ```java
  // File: openapi-sdk-generator-core/src/main/java/org/acme/openapi/generator/SdkGenerator.java
  public final class SdkGenerator {
      public GenerationResult generate(OpenAPI spec, Path outputDir) {
          // 1. Build code model
          CodeModel codeModel = CodeModelBuilder.build(spec, config);

          // 2. Analyze manifesto patterns
          ManifestoPatterns patterns = ManifestoAnalyzer.analyze(spec);

          // 3. Generate models from schemas
          List<GeneratedFile> files = new ArrayList<>();
          for (Schema schema : codeModel.schemas()) {
              Map<String, Object> context = TemplateContextBuilder.buildModelContext(schema, config);
              String code = templateEngine.render("model.mustache", context);
              files.add(new GeneratedFile(schema.name() + ".java", code));
          }

          // 4. Write files
          FileWriter.write(files, outputDir);

          return new GenerationResult(files, codeModel, patterns);
      }
  }
  ```

- [ ] **9.2** Write end-to-end test
  ```java
  @Test
  void shouldGenerateModelsFromPetstore(@TempDir Path tempDir) {
      // Load petstore OpenAPI spec
      OpenAPI spec = loadFixture("petstore-api.yaml");

      // Generate SDK
      SdkGenerator generator = new SdkGenerator(config);
      GenerationResult result = generator.generate(spec, tempDir);

      // Verify Pet.java exists
      Path petFile = tempDir.resolve("com/example/petstore/models/Pet.java");
      assertThat(petFile).exists();

      // Verify content
      String content = Files.readString(petFile);
      assertThat(content).contains("public record Pet(");
      assertThat(content).contains("@JsonProperty");
  }
  ```

- [ ] **9.3** Verify generated code compiles
  ```java
  @Test
  void shouldGenerateCompilableCode(@TempDir Path tempDir) {
      // Generate SDK
      GenerationResult result = generator.generate(spec, tempDir);

      // Compile with JavaCompiler
      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      int compilationResult = compiler.run(null, null, null,
          generatedFiles.toArray(new String[0]));

      assertThat(compilationResult).isEqualTo(0); // Success
  }
  ```

- [ ] **9.4** Run full Week 3 test suite
  ```bash
  ./mvnw clean test -pl openapi-sdk-generator-core
  ```

**Validation**: Petstore.yaml → Pet.java (compiles successfully)

---

### Week 4: Remaining Detectors & Polish (Days 16-20)

#### Day 16-17: Remaining Detectors (0/10 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 8-10 hours
**Dependencies**: 2.1-2.8 (detector foundation)

- [ ] **10.1** Implement `AuthSchemeAnalyzer.java` (Manifesto Section 9.1)
  ```java
  public static AuthSchemePattern analyze(OpenAPI spec) {
      // Scan spec.getComponents().getSecuritySchemes()
      // Categorize: bearer, apiKey, oauth2, basic
      // Check if auth required by default (global security)
  }
  ```

- [ ] **10.2** Implement `UriConventionDetector.java` (Manifesto Section 1.2)
  - Analyze path segments for naming convention
  - Detect kebab-case, camelCase, snake_case, lowercase
  - Return dominant convention + consistency flag

- [ ] **10.3** Implement `ResourceNamingDetector.java` (Manifesto Section 1.1)
  - Check collection resources for plural nouns
  - Simple heuristic: ends with 's', 'es', 'ies'
  - Return list of non-compliant paths

- [ ] **10.4** Implement `RateLimitDetector.java` (Manifesto Section 10.1)
  - Scan response headers for X-RateLimit-* or RateLimit-*
  - Check for 429 status code definition
  - Return pattern with compliance flags

- [ ] **10.5** Implement `ETagDetector.java` (Manifesto Section 8.1)
  - Check GET responses for ETag headers
  - Check PUT/PATCH/DELETE for If-Match parameters
  - Return pattern with conditional request support

- [ ] **10.6** Implement `DocumentationAnalyzer.java` (Manifesto Section 13)
  - Calculate description completeness (operations with summary+description)
  - Calculate operationId completeness
  - Calculate example completeness
  - Return quality scores + threshold check

- [ ] **10.7** Write comprehensive tests for all detectors
  ```java
  @Test void shouldDetectBearerAuth()
  @Test void shouldDetectKebabCase()
  @Test void shouldDetectPluralNouns()
  @Test void shouldDetectRateLimitHeaders()
  @Test void shouldDetectETagSupport()
  @Test void shouldCalculateDocumentationQuality()
  ```

- [ ] **10.8** Update `ManifestoAnalyzer.java` to use all detectors
  ```java
  public static ManifestoPatterns analyze(OpenAPI spec) {
      return new ManifestoPatterns(
          ErrorSchemaDetector.detect(spec),
          PaginationDetector.detect(spec),
          AuthSchemeAnalyzer.analyze(spec),
          VersioningDetector.detect(spec),
          UriConventionDetector.detect(spec),
          ResourceNamingDetector.detect(spec),
          RateLimitDetector.detect(spec),
          ETagDetector.detect(spec),
          DocumentationAnalyzer.analyze(spec)
      );
  }
  ```

- [ ] **10.9** Create comprehensive test fixture with all patterns
  ```yaml
  # src/test/resources/fixtures/comprehensive-api.yaml
  # Include: Error schema, cursor pagination, versioning, kebab-case URIs,
  # plural resources, rate limit headers, ETag support, complete docs
  ```

- [ ] **10.10** Integration test: comprehensive-api.yaml → full analysis
  ```java
  @Test
  void shouldDetectAllManifestoPatterns() {
      OpenAPI spec = loadFixture("comprehensive-api.yaml");
      ManifestoPatterns patterns = ManifestoAnalyzer.analyze(spec);

      assertThat(patterns.errorSchema().isManifestoCompliant()).isTrue();
      assertThat(patterns.paginationPattern()).isEqualTo(CURSOR);
      assertThat(patterns.authSchemes().requiresAuthByDefault()).isTrue();
      assertThat(patterns.uriConventions().isKebabCase()).isTrue();
      assertThat(patterns.resourceNaming().allCompliant()).isTrue();
      assertThat(patterns.rateLimitPattern().fullyCompliant()).isTrue();
      assertThat(patterns.etagPattern().hasSupport()).isTrue();
      assertThat(patterns.documentationQuality().meetsThreshold()).isTrue();
  }
  ```

**Validation**: All 9 detectors working, comprehensive test passes

---

#### Day 18-19: API Client Template (0/6 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 6-8 hours
**Dependencies**: 7.1-9.4 (CodeModel + basic generation working)

- [ ] **11.1** Create `api.mustache` template
  ```mustache
  {{! File: openapi-sdk-generator-core/src/main/resources/templates/java/api.mustache }}
  package {{package}}.client;

  import {{package}}.models.*;
  import {{package}}.exceptions.*;
  import org.acme.openapi.runtime.http.HttpClient;

  /**
   * {{summary}}
   * {{description}}
   */
  public final class {{classname}} {
      private final HttpClient httpClient;
      private final String basePath;

      public {{classname}}(HttpClient httpClient, String basePath) {
          this.httpClient = httpClient;
          this.basePath = basePath;
      }

      {{#operations}}
      {{#operation}}
      /**
       * {{summary}}
       * {{notes}}
       {{#allParams}}
       * @param {{paramName}} {{description}}
       {{/allParams}}
       * @return {{returnType}}
       */
      public {{returnType}} {{operationId}}({{#allParams}}{{dataType}} {{paramName}}{{^-last}}, {{/-last}}{{/allParams}}) {
          // TODO: Implementation in next phase
          throw new UnsupportedOperationException("Not yet implemented");
      }
      {{/operation}}
      {{/operations}}
  }
  ```

- [ ] **11.2** Implement API client context builder
  ```java
  public class TemplateContextBuilder {
      public static Map<String, Object> buildApiContext(
          List<Operation> operations,
          GeneratorConfig config
      ) {
          // Group operations by tag
          // Build method contexts with parameters, return types
          // Add package, classname
      }
  }
  ```

- [ ] **11.3** Update `SdkGenerator` to generate API clients
  ```java
  // In SdkGenerator.generate():
  // Group operations by tag
  Map<String, List<Operation>> operationsByTag = codeModel.operationsByTag();
  for (Map.Entry<String, List<Operation>> entry : operationsByTag.entrySet()) {
      Map<String, Object> context = TemplateContextBuilder.buildApiContext(
          entry.getValue(), config
      );
      String code = templateEngine.render("api.mustache", context);
      files.add(new GeneratedFile(entry.getKey() + "ApiClient.java", code));
  }
  ```

- [ ] **11.4** Write tests for API client generation
  ```java
  @Test
  void shouldGenerateApiClientFromOperations() {
      List<Operation> operations = createPetOperations();
      Map<String, Object> context = buildApiContext(operations, config);

      String code = templateEngine.render("api.mustache", context);

      assertThat(code).contains("public final class PetApiClient");
      assertThat(code).contains("public Pet getPetById(Long petId)");
  }
  ```

- [ ] **11.5** End-to-end test: petstore → PetApiClient.java
  ```java
  @Test
  void shouldGenerateApiClientFromPetstore(@TempDir Path tempDir) {
      OpenAPI spec = loadFixture("petstore-api.yaml");
      GenerationResult result = generator.generate(spec, tempDir);

      Path apiFile = tempDir.resolve("com/example/petstore/client/PetApiClient.java");
      assertThat(apiFile).exists();

      String content = Files.readString(apiFile);
      assertThat(content).contains("public Pet getPetById");
      assertThat(content).contains("public void addPet");
  }
  ```

- [ ] **11.6** Verify complete SDK structure
  ```
  target/generated-sources/openapi/
  ├── com/example/petstore/
  │   ├── client/
  │   │   └── PetApiClient.java      ✅
  │   └── models/
  │       ├── Pet.java                ✅
  │       ├── User.java               ✅
  │       └── Order.java              ✅
  ```

**Validation**: Complete SDK structure with models + API client

---

#### Day 20: Documentation & Polish (0/5 tasks complete)

**Status**: 🔴 Not Started
**Estimated Time**: 3-4 hours
**Dependencies**: All previous tasks

- [ ] **12.1** Update `README.md` in `openapi-sdk-generator-core`
  - Architecture overview
  - Usage examples
  - Development setup

- [ ] **12.2** Add comprehensive JavaDoc to all public classes
  - ManifestoAnalyzer + all detectors
  - CodeModelBuilder
  - SdkGenerator
  - TemplateEngine

- [ ] **12.3** Run Spotless formatting on all modules
  ```bash
  ./mvnw spotless:apply
  ```

- [ ] **12.4** Run full test suite across all modules
  ```bash
  ./mvnw clean verify
  ```

- [ ] **12.5** Document Phase 2 completion in this tracker
  - Mark all tasks as complete
  - Update "Last Session Summary"
  - Set "Next Session Priority" to Phase 3

**Validation**: All tests pass, code formatted, documentation complete

---

## Key Decisions Made

### 🔥 Architecture: Extend OpenAPI Generator (REVISED)
- ✅ **Decision**: Extend `AbstractJavaCodegen` from OpenAPI Generator instead of building from scratch
- **Rationale**:
  - Reuse 90% of generation logic (parsing, templates, HTTP clients, serialization)
  - Reduce implementation time from 8-12 weeks to 2-4 weeks
  - Focus effort on manifesto-aware enhancements (our unique value)
  - Battle-tested infrastructure used by thousands of companies
- **Impact**: Simplified module structure, no custom Maven plugin needed
- **Reference**: See [EXTENSION-STRATEGY.md](./EXTENSION-STRATEGY.md)
- **Date**: 2025-01-24 (Revised from scratch approach)

### Module Structure
- ✅ **Decision**: Two modules (generator-core extends OpenAPI Generator, runtime library)
- **Rationale**: Generator extends AbstractJavaCodegen, runtime provides manifesto classes
- **Date**: 2025-01-24 (Revised)

### Plural Noun Detection Strategy
- ✅ **Decision**: Simple heuristic for MVP (ends with 's', 'es', 'ies')
- **Rationale**: Zero dependencies, good enough for 90% of cases
- **Future**: Can upgrade to NLP library (atteo/evo-inflector) in Phase 6
- **Date**: 2025-01-24

### HTTP Client Priority
- ✅ **Decision**: Java HttpClient only in Phase 3
- **Rationale**: Zero external dependencies, validate approach first
- **Future**: Add OkHttp and Apache HttpClient in Phase 6
- **Date**: 2025-01-24

### Template Complexity
- ✅ **Decision**: Start with simple templates (models, basic API clients)
- **Rationale**: Get basic generation working, iterate incrementally
- **Future**: Add sync/async variants, request builders in later phases
- **Date**: 2025-01-24

### Test Strategy
- ✅ **Decision**: Unit tests per component + integration tests per milestone
- **Rationale**: Fast feedback loop, comprehensive coverage
- **Date**: 2025-01-24

---

## Blockers & Questions

### Active Blockers
- None currently

### Pending Questions
- None currently

### Resolved
- ✅ **Q**: Which NLP library for plural detection?
  **A**: Use simple heuristic for MVP, defer library decision to Phase 6

- ✅ **Q**: Should we generate sync + async methods in Phase 2?
  **A**: No, defer async to Phase 4 (focus on core functionality first)

---

## Last Session Summary

**Session Date**: 2025-11-24
**Duration**: ~1 hour
**Work Completed**:
- ✅ Created `openapi-sdk-generator-core` module structure
- ✅ Created `openapi-sdk-runtime-java` module structure
- ✅ Added OpenAPI Generator 7.10.0 dependency to parent pom.xml
- ✅ Added new modules to parent pom reactor
- ✅ Implemented `ManifestoJavaGenerator` skeleton class extending `AbstractJavaCodegen`
- ✅ Registered generator via Java SPI (Service Provider Interface)
- ✅ Created 6 passing tests for `ManifestoJavaGenerator`
- ✅ Verified full build: 279 tests passing across all 7 modules

**Key Achievements**:
- **🎯 Foundation Complete**: SDK generator skeleton implemented and tested
- **✅ All Tests Pass**: 279 tests across project (260 + 13 + 6 new generator tests)
- **🏗️ Module Structure**: Two-module architecture ready (generator-core + runtime-java)
- **🔌 SPI Registration**: Generator discoverable by OpenAPI Generator Maven plugin
- **📚 Documentation**: Comprehensive JavaDoc with manifesto section references

**Implementation Details**:
- `ManifestoJavaGenerator` extends `AbstractJavaCodegen` (OpenAPI Generator base class)
- Generator name: "manifesto-java" (use in Maven/Gradle config)
- Output folder: "generated-code/manifesto-java"
- Java 25 configured with preview features enabled
- Template placeholders ready for manifesto pattern injection

**Next Session Action**:
1. Implement `ManifestoPatterns` result records (ErrorSchema, PaginationPattern, etc.)
2. Create `ManifestoAnalyzer` orchestrator class
3. Implement first detector: `ErrorSchemaDetector` with tests

---

## Progress Summary

### Overall Progress
- **Phase 1 (Core Foundation)**: 33% (Module structure + generator skeleton complete)
- **Phase 2 (Manifesto Integration)**: 0% implementation, 100% design
- **Phase 3 (HTTP Client)**: 0% implementation, 100% design
- **⏭️ Phase 4 (Async Support)**: Skipped (focusing on synchronous operations for MVP)
- **⏭️ Phase 5 (Maven Plugin)**: Skipped (reusing `openapi-generator-maven-plugin`)
- **Phase 6 (Polish)**: 0%

### Current Sprint (Week 1, Days 1-2)
- **Tasks Completed**: 6/6 foundation tasks ✅
  - ✅ Task 1.1: Created `openapi-sdk-generator-core` module structure
  - ✅ Task 1.2: Created `openapi-sdk-runtime-java` module structure
  - ✅ Task 1.3: Updated parent pom.xml with new modules
  - ✅ Task 1.4: Created generator-core pom.xml with OpenAPI Generator dependency
  - ✅ Task 1.5: Created runtime-java pom.xml
  - ✅ Task 1.6: Implemented and tested `ManifestoJavaGenerator` skeleton (6 tests passing)
- **Next Tasks**: Implement ManifestoAnalyzer result records and detectors
- **Blocking Issues**: None

### Test Coverage (Target: >85%)
- `openapi-sdk-generator-core`: 6 tests passing (generator skeleton)
- `openapi-sdk-runtime-java`: No tests yet (no implementation)
- Full project: 279 tests passing across all modules

---

## Quick Commands Reference

```bash
# Run tests for specific module
./mvnw test -pl openapi-sdk-generator-core

# Run all tests
./mvnw clean test

# Run tests with coverage
./mvnw clean test jacoco:report

# Format code
./mvnw spotless:apply

# Full build with tests
./mvnw clean verify

# Skip tests (for quick compile check)
./mvnw clean compile -DskipTests

# Run single test
./mvnw test -Dtest=ErrorSchemaDetectorTest

# Run tests in specific package
./mvnw test -Dtest="org.acme.openapi.generator.analyzer.*"
```

---

**End of Implementation Plan**

**Current Status**: Ready to begin implementation
**Next Action**: Start with Task 1.1 - Create module directory structure
