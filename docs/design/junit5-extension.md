# JUnit5 OpenAPI Standards Extension - Design & Implementation Guide

**Version**: 1.0.0
**Last Updated**: 2026-12-07
**Status**: ✅ Implemented (Historical Design Reference)

> **As-Built Note**: Implemented across `openapi-standards-core` (unified fluent `StandardsBuilder` with 59 rules; see [`docs/RULES.md`](../RULES.md)) and `openapi-standards-junit5` (`@OpenApiSpec`, `@ValidateStandards`, `OpenApiStandardsExtension`). Dependency versions in the example POM snippets below reflect the original design draft; see the root [`pom.xml`](../../pom.xml) for current versions.

---

## Table of Contents

1. [Overview](#overview)
2. [Architecture](#architecture)
3. [Core API Design](#core-api-design)
4. [Module Structure](#module-structure)
5. [Rule Implementation Pattern](#rule-implementation-pattern)
6. [Violation Reporting](#violation-reporting)
7. [Exception Mechanism](#exception-mechanism)
8. [Parser Integration](#parser-integration)
9. [Testing Strategy](#testing-strategy)
10. [Extension Points](#extension-points)
11. [Implementation Roadmap](#implementation-roadmap)
12. [Appendix: Code Templates](#appendix-code-templates)

---

## Overview

### Purpose

This document specifies the design and implementation of a **JUnit5 extension for validating OpenAPI specifications** against the standards defined in the OpenAPI Standards Manifesto. The framework enables **test-driven API design** through a fluent API similar to ArchUnit.

### Key Features

- ✅ **Fluent API**: Readable, chainable validation DSL
- ✅ **Comprehensive Rule Set**: All manifesto standards as testable rules
- ✅ **Rich Violation Reports**: Detailed error messages with location and suggestions
- ✅ **Exception Support**: Justified deviations from SHOULD rules
- ✅ **Custom Rules**: Extension points for organization-specific validation
- ✅ **Parallel Execution**: Performance-optimized rule evaluation
- ✅ **JUnit5 Integration**: Seamless test framework integration

### Design Principles

1. **Discoverability**: IDE autocomplete guides users to available checks
2. **Composability**: Rules can be combined and reused
3. **Fail-Fast**: Clear, actionable error messages
4. **Extensibility**: Easy to add custom rules
5. **Performance**: Parallel rule execution for large specs

---

## Architecture

### Layered Architecture

```
┌───────────────────────────────────────────────────────────────┐
│                    USER TEST LAYER                            │
│  @Test void shouldConformToStandards() { ... }                │
└─────────────────────────┬─────────────────────────────────────┘
                          │
┌─────────────────────────▼─────────────────────────────────────┐
│                   FLUENT API LAYER                            │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐        │
│  │   OpenApi    │  │  Standards   │  │  Checkers    │        │
│  │  Standards   │→ │   Builder    │→ │  (Resource,  │        │
│  │  (Entry)     │  │              │  │  Security,   │        │
│  │              │  │              │  │  HttpMethod) │        │
│  └──────────────┘  └──────────────┘  └──────────────┘        │
└─────────────────────────┬─────────────────────────────────────┘
                          │
┌─────────────────────────▼─────────────────────────────────────┐
│                 VALIDATION ENGINE LAYER                       │
│  ┌────────────────┐  ┌────────────────┐  ┌─────────────┐     │
│  │ Validation     │  │ Rule           │  │ Exception   │     │
│  │ Context        │→ │ Registry       │→ │ Handler     │     │
│  │                │  │                │  │             │     │
│  └────────────────┘  └────────────────┘  └─────────────┘     │
│                                                                │
│  ┌────────────────┐  ┌────────────────┐                       │
│  │ Rule           │  │ Violation      │                       │
│  │ Executor       │→ │ Collector      │                       │
│  │ (Parallel)     │  │                │                       │
│  └────────────────┘  └────────────────┘                       │
└─────────────────────────┬─────────────────────────────────────┘
                          │
┌─────────────────────────▼─────────────────────────────────────┐
│                   PARSER LAYER                                │
│  ┌────────────────┐  ┌────────────────┐  ┌─────────────┐     │
│  │ OpenAPI        │  │ Schema         │  │ Reference   │     │
│  │ Parser         │→ │ Resolver       │→ │ Expander    │     │
│  │ (Swagger)      │  │                │  │             │     │
│  └────────────────┘  └────────────────┘  └─────────────┘     │
└───────────────────────────────────────────────────────────────┘
```

### Component Responsibilities

| Layer | Component | Responsibility |
|-------|-----------|----------------|
| **Fluent API** | `OpenApiStandards` | Entry point factory, spec loading |
| | `StandardsBuilder` | Accumulates rules, orchestrates validation |
| | `*Checker` classes | Domain-specific rule builder interfaces |
| **Validation Engine** | `ValidationContext` | Holds spec, rules, exceptions, configuration |
| | `RuleRegistry` | Stores and categorizes validation rules |
| | `RuleExecutor` | Parallel execution of rules |
| | `ViolationCollector` | Aggregates and formats violations |
| | `ExceptionHandler` | Filters violations based on justified exceptions |
| **Parser** | `OpenApiParser` | Swagger Parser wrapper, loads YAML/JSON |
| | `SchemaResolver` | Resolves `$ref` references |
| | `ReferenceExpander` | Expands inline vs component schemas |

---

## Core API Design

### Entry Point API

```java
package org.acme.openapi.standards;

public final class OpenApiStandards {

    /**
     * Load OpenAPI specification from file path.
     * Supports YAML and JSON formats.
     *
     * @param specPath Path to OpenAPI spec file
     * @return StandardsBuilder for fluent validation
     * @throws OpenApiParseException if spec cannot be parsed
     */
    public static StandardsBuilder from(String specPath) {
        OpenAPI spec = OpenApiParser.parse(specPath);
        return new StandardsBuilder(spec);
    }

    /**
     * Load OpenAPI specification from classpath resource.
     *
     * @param resourcePath Classpath resource path
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromResource(String resourcePath) {
        OpenAPI spec = OpenApiParser.parseResource(resourcePath);
        return new StandardsBuilder(spec);
    }

    /**
     * Load OpenAPI specification from URL.
     *
     * @param url URL to OpenAPI spec
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder fromUrl(String url) {
        OpenAPI spec = OpenApiParser.parseUrl(url);
        return new StandardsBuilder(spec);
    }

    /**
     * Use pre-parsed OpenAPI object.
     *
     * @param spec OpenAPI specification object
     * @return StandardsBuilder for fluent validation
     */
    public static StandardsBuilder from(OpenAPI spec) {
        return new StandardsBuilder(spec);
    }
}
```

### Standards Builder API

```java
package org.acme.openapi.standards;

public final class StandardsBuilder {

    private final ValidationContext context;

    StandardsBuilder(OpenAPI spec) {
        this.context = new ValidationContext(spec);
    }

    // ═══════════════════════════════════════════════════════════
    // Structural Standards
    // ═══════════════════════════════════════════════════════════

    /**
     * Begin resource naming validation checks.
     * @return ResourceNamingChecker for fluent rule chaining
     */
    public ResourceNamingChecker checkResourceNaming() {
        return new ResourceNamingChecker(this, context);
    }

    /**
     * Begin resource nesting validation checks.
     * @return ResourceNestingChecker for fluent rule chaining
     */
    public ResourceNestingChecker checkResourceNesting() {
        return new ResourceNestingChecker(this, context);
    }

    /**
     * Begin versioning validation checks.
     * @return VersioningChecker for fluent rule chaining
     */
    public VersioningChecker checkVersioning() {
        return new VersioningChecker(this, context);
    }

    /**
     * Begin schema validation checks.
     * @return SchemaChecker for fluent rule chaining
     */
    public SchemaChecker checkSchemas() {
        return new SchemaChecker(this, context);
    }

    // ═══════════════════════════════════════════════════════════
    // Operational Standards
    // ═══════════════════════════════════════════════════════════

    /**
     * Begin HTTP method validation checks.
     * @return HttpMethodChecker for fluent rule chaining
     */
    public HttpMethodChecker checkHttpMethods() {
        return new HttpMethodChecker(this, context);
    }

    /**
     * Begin status code validation checks.
     * @return StatusCodeChecker for fluent rule chaining
     */
    public StatusCodeChecker checkStatusCodes() {
        return new StatusCodeChecker(this, context);
    }

    /**
     * Begin error format validation checks.
     * @return ErrorFormatChecker for fluent rule chaining
     */
    public ErrorFormatChecker checkErrorFormat() {
        return new ErrorFormatChecker(this, context);
    }

    /**
     * Begin pagination validation checks.
     * @return PaginationChecker for fluent rule chaining
     */
    public PaginationChecker checkPagination() {
        return new PaginationChecker(this, context);
    }

    // ═══════════════════════════════════════════════════════════
    // Security Standards
    // ═══════════════════════════════════════════════════════════

    /**
     * Begin security validation checks.
     * @return SecurityChecker for fluent rule chaining
     */
    public SecurityChecker checkSecurity() {
        return new SecurityChecker(this, context);
    }

    /**
     * Begin rate limiting validation checks.
     * @return RateLimitChecker for fluent rule chaining
     */
    public RateLimitChecker checkRateLimiting() {
        return new RateLimitChecker(this, context);
    }

    /**
     * Begin CORS validation checks.
     * @return CorsChecker for fluent rule chaining
     */
    public CorsChecker checkCors() {
        return new CorsChecker(this, context);
    }

    // ═══════════════════════════════════════════════════════════
    // Documentation Standards
    // ═══════════════════════════════════════════════════════════

    /**
     * Begin documentation validation checks.
     * @return DocumentationChecker for fluent rule chaining
     */
    public DocumentationChecker checkDocumentation() {
        return new DocumentationChecker(this, context);
    }

    // ═══════════════════════════════════════════════════════════
    // Custom Rules
    // ═══════════════════════════════════════════════════════════

    /**
     * Add custom validation rule.
     *
     * @param validator Function that validates spec and returns violations
     * @return this builder for chaining
     */
    public StandardsBuilder checkCustom(Function<OpenAPI, List<Violation>> validator) {
        context.addRule(new CustomValidationRule(validator));
        return this;
    }

    /**
     * Add custom validation rule with name.
     *
     * @param ruleName Name for the custom rule
     * @param validator Function that validates spec and returns violations
     * @return this builder for chaining
     */
    public StandardsBuilder checkCustom(String ruleName,
                                       Function<OpenAPI, List<Violation>> validator) {
        context.addRule(new CustomValidationRule(ruleName, validator));
        return this;
    }

    // ═══════════════════════════════════════════════════════════
    // Execution
    // ═══════════════════════════════════════════════════════════

    /**
     * Execute all registered validation rules.
     * Throws OpenApiValidationException if violations found.
     *
     * @throws OpenApiValidationException if spec violates any standards
     */
    public void validate() {
        List<Violation> violations = RuleExecutor.execute(context);

        if (!violations.isEmpty()) {
            throw new OpenApiValidationException(violations);
        }
    }

    /**
     * Execute validation and return violations without throwing.
     * Useful for custom reporting or integrations.
     *
     * @return List of violations (empty if all checks pass)
     */
    public List<Violation> getViolations() {
        return RuleExecutor.execute(context);
    }

    /**
     * Check if spec conforms to all registered rules.
     *
     * @return true if no violations, false otherwise
     */
    public boolean isValid() {
        return getViolations().isEmpty();
    }
}
```

### Checker API Example (ResourceNamingChecker)

```java
package org.acme.openapi.standards.checkers;

public final class ResourceNamingChecker {

    private final StandardsBuilder builder;
    private final ValidationContext context;

    public ResourceNamingChecker(StandardsBuilder builder, ValidationContext context) {
        this.builder = builder;
        this.context = context;
    }

    /**
     * MUST: Collection resources use plural nouns.
     * Validates paths like /users, /invoices (not /user, /invoice).
     *
     * @return ExceptionalRule for exception handling
     */
    public ExceptionalRule collectionsMustUsePluralNouns() {
        ValidationRule rule = new CollectionPluralNounsRule();
        context.addRule(rule);
        return new ExceptionalRule(builder, context, rule);
    }

    /**
     * MUST: Path segments use kebab-case for multi-word names.
     * Validates paths like /user-profiles (not /userProfiles or /user_profiles).
     *
     * @return ExceptionalRule for exception handling
     */
    public ExceptionalRule pathSegmentsMustUseKebabCase() {
        ValidationRule rule = new KebabCasePathRule();
        context.addRule(rule);
        return new ExceptionalRule(builder, context, rule);
    }

    /**
     * SHOULD NOT: Avoid verbs in path names.
     * Validates paths don't contain getUser, createInvoice, etc.
     *
     * @return ExceptionalRule for exception handling
     */
    public ExceptionalRule shouldNotIncludeVerbs() {
        ValidationRule rule = new NoVerbsInPathRule();
        context.addRule(rule);
        return new ExceptionalRule(builder, context, rule);
    }

    // Return builder for chaining to other checker methods
    StandardsBuilder and() {
        return builder;
    }
}
```

### Exceptional Rule API

```java
package org.acme.openapi.standards;

/**
 * Supports exception handling for SHOULD rules.
 * Allows justified deviations with documentation.
 */
public final class ExceptionalRule {

    private final StandardsBuilder builder;
    private final ValidationContext context;
    private final ValidationRule rule;

    ExceptionalRule(StandardsBuilder builder, ValidationContext context, ValidationRule rule) {
        this.builder = builder;
        this.context = context;
        this.rule = rule;
    }

    /**
     * Add path exception for this rule.
     *
     * @param pathPattern Path pattern to except (supports wildcards)
     * @return this for chaining
     */
    public ExceptionalRule except(String pathPattern) {
        context.addException(rule, pathPattern);
        return this;
    }

    /**
     * Add multiple path exceptions for this rule.
     *
     * @param pathPatterns Path patterns to except
     * @return this for chaining
     */
    public ExceptionalRule except(String... pathPatterns) {
        for (String pattern : pathPatterns) {
            context.addException(rule, pattern);
        }
        return this;
    }

    /**
     * Document justification for exception.
     * Appears in validation reports.
     *
     * @param justification Reason for exception
     * @return builder for continuing validation chain
     */
    public StandardsBuilder withJustification(String justification) {
        context.setJustification(rule, justification);
        return builder;
    }

    // Implicit conversion back to builder
    public ResourceNamingChecker checkResourceNaming() {
        return builder.checkResourceNaming();
    }

    public SecurityChecker checkSecurity() {
        return builder.checkSecurity();
    }

    // ... other checker methods for fluent chaining
}
```

### Complete Usage Example

```java
package org.acme.test;

import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

class UserApiStandardsTest {

    @Test
    void shouldConformToAllStandards() {
        OpenApiStandards.from("src/main/resources/user-api.yaml")

            // Structural standards
            .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
                .shouldNotIncludeVerbs()

            .checkResourceNesting()
                .maximumDepth(3)

            .checkVersioning()
                .pathsMustIncludeVersion()

            .checkSchemas()
                .noInlineSchemas()
                .allSchemasNamed()

            // Operational standards
            .checkHttpMethods()
                .getMustBeSafeAndIdempotent()
                .postCreationReturns201WithLocation()
                .putMustReplaceEntireResource()
                .deleteMustBeIdempotent()

            .checkStatusCodes()
                .successResponsesMustUse2xx()
                .use429ForRateLimiting()

            .checkErrorFormat()
                .allErrorResponsesUseStandardSchema()

            // Security standards
            .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .productionServersMustUseHttps()
                .noSensitiveDataInUrls()
                .except("/health", "/metrics")  // Public endpoints
                .withJustification("Health check and metrics are public monitoring endpoints")

            // Documentation standards
            .checkDocumentation()
                .infoObjectComplete()
                .allOperationsHaveDescriptions()
                .allOperationsHaveOperationId()

            // Execute all checks
            .validate();
    }

    @Test
    void shouldAllowCustomRules() {
        OpenApiStandards.from("src/main/resources/user-api.yaml")
            .checkCustom("organizationTitlePrefix", spec -> {
                String title = spec.getInfo().getTitle();
                if (!title.startsWith("Acme")) {
                    return List.of(new Violation(
                        "organizationTitlePrefix",
                        "API title must start with 'Acme'",
                        "info.title",
                        null,
                        title,
                        "Acme " + title,
                        "Prefix title with 'Acme' per organization standards"
                    ));
                }
                return List.of();
            })
            .validate();
    }
}
```

---

## Module Structure

### Maven Multi-Module Project

```
api-sdks/
├── pom.xml                              # Parent POM
├── OPENAPI-STANDARDS-MANIFESTO.md       # Standards document
├── JUNIT5-EXTENSION-DESIGN.md           # This document
│
├── openapi-standards-core/              # Core validation engine
│   ├── pom.xml
│   └── src/
│       ├── main/java/org/acme/openapi/
│       │   ├── standards/
│       │   │   ├── OpenApiStandards.java
│       │   │   ├── StandardsBuilder.java
│       │   │   └── ValidationContext.java
│       │   ├── checkers/
│       │   │   ├── ResourceNamingChecker.java
│       │   │   ├── ResourceNestingChecker.java
│       │   │   ├── VersioningChecker.java
│       │   │   ├── SchemaChecker.java
│       │   │   ├── HttpMethodChecker.java
│       │   │   ├── StatusCodeChecker.java
│       │   │   ├── ErrorFormatChecker.java
│       │   │   ├── PaginationChecker.java
│       │   │   ├── SecurityChecker.java
│       │   │   ├── RateLimitChecker.java
│       │   │   ├── CorsChecker.java
│       │   │   └── DocumentationChecker.java
│       │   ├── rules/
│       │   │   ├── ValidationRule.java
│       │   │   ├── ExceptionalRule.java
│       │   │   ├── CustomValidationRule.java
│       │   │   ├── ResourceNamingRules.java
│       │   │   ├── HttpMethodRules.java
│       │   │   ├── SecurityRules.java
│       │   │   └── DocumentationRules.java
│       │   ├── violations/
│       │   │   ├── Violation.java
│       │   │   ├── ViolationCollector.java
│       │   │   ├── ViolationFormatter.java
│       │   │   └── OpenApiValidationException.java
│       │   ├── engine/
│       │   │   ├── RuleRegistry.java
│       │   │   ├── RuleExecutor.java
│       │   │   └── ExceptionHandler.java
│       │   └── parser/
│       │       ├── OpenApiParser.java
│       │       ├── SchemaResolver.java
│       │       └── ReferenceExpander.java
│       └── test/java/org/acme/openapi/
│           ├── standards/
│           │   └── OpenApiStandardsTest.java
│           ├── rules/
│           │   ├── ResourceNamingRulesTest.java
│           │   └── SecurityRulesTest.java
│           └── fixtures/
│               ├── valid-api.yaml
│               ├── invalid-naming.yaml
│               └── invalid-security.yaml
│
├── openapi-standards-junit5/            # JUnit5 integration (Phase 3)
│   ├── pom.xml
│   └── src/main/java/org/acme/openapi/junit5/
│       ├── OpenApiStandardsExtension.java
│       └── annotations/
│           ├── OpenApiSpec.java
│           └── ValidateStandards.java
│
└── openapi-standards-examples/          # Usage examples
    ├── pom.xml
    └── src/
        ├── main/resources/
        │   ├── petstore-api.yaml
        │   └── user-management-api.yaml
        └── test/java/examples/
            ├── PetstoreStandardsTest.java
            └── UserManagementStandardsTest.java
```

### Parent POM Configuration

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>org.acme</groupId>
    <artifactId>openapi-standards-parent</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <modules>
        <module>openapi-standards-core</module>
        <module>openapi-standards-junit5</module>
        <module>openapi-standards-examples</module>
    </modules>

    <properties>
        <maven.compiler.release>25</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>

        <!-- Dependencies -->
        <junit.version>5.10.1</junit.version>
        <assertj.version>3.27.6</assertj.version>
        <swagger-parser.version>2.1.20</swagger-parser.version>
        <snakeyaml.version>2.2</snakeyaml.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <!-- OpenAPI Parsing -->
            <dependency>
                <groupId>io.swagger.parser.v3</groupId>
                <artifactId>swagger-parser</artifactId>
                <version>${swagger-parser.version}</version>
            </dependency>

            <!-- YAML -->
            <dependency>
                <groupId>org.yaml</groupId>
                <artifactId>snakeyaml</artifactId>
                <version>${snakeyaml.version}</version>
            </dependency>

            <!-- Testing -->
            <dependency>
                <groupId>org.junit.jupiter</groupId>
                <artifactId>junit-jupiter</artifactId>
                <version>${junit.version}</version>
                <scope>test</scope>
            </dependency>

            <dependency>
                <groupId>org.assertj</groupId>
                <artifactId>assertj-core</artifactId>
                <version>${assertj.version}</version>
                <scope>test</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>3.14.1</version>
                    <configuration>
                        <compilerArgs>
                            <arg>--enable-preview</arg>
                        </compilerArgs>
                    </configuration>
                </plugin>

                <plugin>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <version>3.5.4</version>
                    <configuration>
                        <argLine>--enable-preview</argLine>
                    </configuration>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

### Core Module POM

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.acme</groupId>
        <artifactId>openapi-standards-parent</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>openapi-standards-core</artifactId>

    <dependencies>
        <!-- OpenAPI Parsing -->
        <dependency>
            <groupId>io.swagger.parser.v3</groupId>
            <artifactId>swagger-parser</artifactId>
        </dependency>

        <!-- YAML -->
        <dependency>
            <groupId>org.yaml</groupId>
            <artifactId>snakeyaml</artifactId>
        </dependency>

        <!-- Testing -->
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>

        <dependency>
            <groupId>org.assertj</groupId>
            <artifactId>assertj-core</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

---

## Rule Implementation Pattern

### ValidationRule Interface

```java
package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import org.acme.openapi.violations.Violation;

import java.util.List;

/**
 * Represents a validation rule that can be applied to an OpenAPI specification.
 */
@FunctionalInterface
public interface ValidationRule {

    /**
     * Validate the OpenAPI specification.
     *
     * @param spec OpenAPI specification to validate
     * @return List of violations (empty if validation passes)
     */
    List<Violation> validate(OpenAPI spec);

    /**
     * Rule name for reporting.
     * Default implementation uses class simple name.
     *
     * @return Rule name
     */
    default String name() {
        return getClass().getSimpleName();
    }

    /**
     * Human-readable rule description.
     *
     * @return Rule description
     */
    default String description() {
        return "Validates OpenAPI specification against standard";
    }

    /**
     * Requirement level (MUST, SHOULD, MAY) per RFC 2119.
     *
     * @return Requirement level
     */
    default RequirementLevel level() {
        return RequirementLevel.MUST;
    }
}

enum RequirementLevel {
    MUST,
    SHOULD,
    MAY
}
```

### Example Rule Implementation

```java
package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import org.acme.openapi.violations.Violation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Validates that collection resources use plural nouns.
 * Example: /users not /user, /invoices not /invoice
 */
public final class CollectionPluralNounsRule implements ValidationRule {

    private static final Pattern SINGULAR_COLLECTION = Pattern.compile(
        "^/v\\d+/([a-z-]+)$"  // Matches /v1/user but not /v1/users
    );

    @Override
    public List<Violation> validate(OpenAPI spec) {
        List<Violation> violations = new ArrayList<>();

        if (spec.getPaths() == null) {
            return violations;
        }

        for (Map.Entry<String, PathItem> entry : spec.getPaths().entrySet()) {
            String path = entry.getKey();
            PathItem pathItem = entry.getValue();

            // Check if this is a collection endpoint (has GET returning array)
            if (isCollectionEndpoint(pathItem) && appearsSingular(path)) {
                violations.add(createViolation(path));
            }
        }

        return violations;
    }

    @Override
    public String name() {
        return "collectionsMustUsePluralNouns";
    }

    @Override
    public String description() {
        return "Collection resources MUST use plural nouns (e.g., /users not /user)";
    }

    @Override
    public RequirementLevel level() {
        return RequirementLevel.MUST;
    }

    private boolean isCollectionEndpoint(PathItem pathItem) {
        // Check if GET operation returns an array schema
        if (pathItem.getGet() == null) {
            return false;
        }

        return pathItem.getGet().getResponses().values().stream()
            .anyMatch(response -> isArrayResponse(response));
    }

    private boolean isArrayResponse(ApiResponse response) {
        if (response.getContent() == null) {
            return false;
        }

        return response.getContent().values().stream()
            .anyMatch(mediaType -> {
                Schema<?> schema = mediaType.getSchema();
                return schema != null && "array".equals(schema.getType());
            });
    }

    private boolean appearsSingular(String path) {
        // Extract last segment
        String[] segments = path.split("/");
        String lastSegment = segments[segments.length - 1];

        // Check if it doesn't end with 's' (simple heuristic)
        // More sophisticated: use pluralization library
        return !lastSegment.endsWith("s") && !lastSegment.contains("{");
    }

    private Violation createViolation(String path) {
        String suggestedPath = path + "s";  // Simple pluralization

        return new Violation(
            name(),
            description(),
            "paths." + path,
            null,  // Line number not available from Swagger Parser
            path,
            suggestedPath,
            "Rename path to use plural noun: " + suggestedPath
        );
    }
}
```

### Rule Template for New Rules

```java
package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import org.acme.openapi.violations.Violation;

import java.util.ArrayList;
import java.util.List;

/**
 * TODO: Add rule description
 * Example: Validates that X conforms to Y standard
 */
public final class MyCustomRule implements ValidationRule {

    @Override
    public List<Violation> validate(OpenAPI spec) {
        List<Violation> violations = new ArrayList<>();

        // TODO: Implement validation logic
        // 1. Extract relevant parts of spec
        // 2. Check against standard
        // 3. Create violations for failures

        return violations;
    }

    @Override
    public String name() {
        return "myCustomRule";  // TODO: Change to camelCase rule name
    }

    @Override
    public String description() {
        return "TODO: Human-readable description";
    }

    @Override
    public RequirementLevel level() {
        return RequirementLevel.MUST;  // TODO: Set to MUST/SHOULD/MAY
    }
}
```

---

## Violation Reporting

### Violation Record

```java
package org.acme.openapi.violations;

/**
 * Represents a validation rule violation.
 *
 * @param ruleName Name of the violated rule
 * @param ruleDescription Human-readable rule description
 * @param location JSON path to violation (e.g., "paths./users.get.responses.200")
 * @param lineNumber Optional line number in YAML/JSON source
 * @param actualValue Actual value that violated the rule
 * @param expectedValue Expected value per the standard
 * @param suggestion Actionable suggestion to fix violation
 */
public record Violation(
    String ruleName,
    String ruleDescription,
    String location,
    Integer lineNumber,
    String actualValue,
    String expectedValue,
    String suggestion
) {

    /**
     * Create violation without line number.
     */
    public Violation(String ruleName, String ruleDescription, String location,
                     String actualValue, String expectedValue, String suggestion) {
        this(ruleName, ruleDescription, location, null, actualValue, expectedValue, suggestion);
    }
}
```

### Violation Formatter

```java
package org.acme.openapi.violations;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Formats violations for display in test output.
 */
public final class ViolationFormatter {

    /**
     * Format violations grouped by rule.
     *
     * @param violations List of violations to format
     * @return Formatted multi-line string
     */
    public static String format(List<Violation> violations) {
        if (violations.isEmpty()) {
            return "✅ No violations found";
        }

        StringBuilder output = new StringBuilder();
        output.append("❌ OpenAPI Standards Violations\n\n");

        // Group by rule name
        Map<String, List<Violation>> byRule = violations.stream()
            .collect(Collectors.groupingBy(Violation::ruleName));

        for (Map.Entry<String, List<Violation>> entry : byRule.entrySet()) {
            String ruleName = entry.getKey();
            List<Violation> ruleViolations = entry.getValue();

            output.append(formatRule(ruleName, ruleViolations));
            output.append("\n");
        }

        output.append(String.format("Found %d violations across %d rules.\n",
            violations.size(), byRule.size()));

        return output.toString();
    }

    private static String formatRule(String ruleName, List<Violation> violations) {
        StringBuilder sb = new StringBuilder();

        // Rule header
        sb.append("Rule: ").append(ruleName).append("()\n");

        // Rule description (from first violation)
        if (!violations.isEmpty()) {
            sb.append("Description: ").append(violations.get(0).ruleDescription()).append("\n");
        }

        sb.append("\n");

        // Individual violations
        for (int i = 0; i < violations.size(); i++) {
            Violation v = violations.get(i);
            boolean isLast = (i == violations.size() - 1);

            String prefix = isLast ? "└─" : "├─";
            sb.append(prefix).append(" Location: ").append(v.location());

            if (v.lineNumber() != null) {
                sb.append(" (line ").append(v.lineNumber()).append(")");
            }
            sb.append("\n");

            String indent = isLast ? "   " : "│  ";

            if (v.actualValue() != null) {
                sb.append(indent).append("Actual: ").append(v.actualValue()).append("\n");
            }

            if (v.expectedValue() != null) {
                sb.append(indent).append("Expected: ").append(v.expectedValue()).append("\n");
            }

            if (v.suggestion() != null) {
                sb.append(indent).append("Suggestion: ").append(v.suggestion()).append("\n");
            }

            if (!isLast) {
                sb.append("│\n");
            }
        }

        return sb.toString();
    }
}
```

### OpenApiValidationException

```java
package org.acme.openapi.violations;

import java.util.List;

/**
 * Exception thrown when OpenAPI spec violates standards.
 * Contains formatted violation report.
 */
public class OpenApiValidationException extends AssertionError {

    private final List<Violation> violations;

    public OpenApiValidationException(List<Violation> violations) {
        super(ViolationFormatter.format(violations));
        this.violations = List.copyOf(violations);
    }

    public List<Violation> getViolations() {
        return violations;
    }

    public int getViolationCount() {
        return violations.size();
    }
}
```

### Example Output

```
❌ OpenAPI Standards Violations

Rule: collectionsMustUsePluralNouns()
Description: Collection resources MUST use plural nouns (e.g., /users not /user)

├─ Location: paths./v1/user (line 45)
│  Actual: /v1/user
│  Expected: /v1/users
│  Suggestion: Rename path to use plural noun: /v1/users
│
└─ Location: paths./v1/invoice (line 78)
   Actual: /v1/invoice
   Expected: /v1/invoices
   Suggestion: Rename path to use plural noun: /v1/invoices

Rule: pathSegmentsMustUseKebabCase()
Description: Path segments MUST use kebab-case for multi-word names

├─ Location: paths./v1/userProfiles (line 52)
│  Actual: userProfiles
│  Expected: user-profiles
│  Suggestion: Convert path segment to kebab-case: /v1/user-profiles
│
└─ Location: paths./v1/invoice_items (line 89)
   Actual: invoice_items
   Expected: invoice-items
   Suggestion: Convert path segment to kebab-case: /v1/invoice-items

Found 4 violations across 2 rules.
```

---

## Exception Mechanism

### ValidationContext with Exceptions

```java
package org.acme.openapi.standards;

import io.swagger.v3.oas.models.OpenAPI;
import org.acme.openapi.rules.ValidationRule;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Context for validation execution.
 * Holds spec, rules, exceptions, and configuration.
 */
public final class ValidationContext {

    private final OpenAPI spec;
    private final List<ValidationRule> rules = new ArrayList<>();
    private final Map<ValidationRule, Set<Pattern>> exceptions = new HashMap<>();
    private final Map<ValidationRule, String> justifications = new HashMap<>();

    public ValidationContext(OpenAPI spec) {
        this.spec = Objects.requireNonNull(spec);
    }

    public OpenAPI getSpec() {
        return spec;
    }

    public void addRule(ValidationRule rule) {
        rules.add(rule);
    }

    public List<ValidationRule> getRules() {
        return List.copyOf(rules);
    }

    /**
     * Add path exception for a rule.
     *
     * @param rule Rule to except
     * @param pathPattern Path pattern (supports * wildcard)
     */
    public void addException(ValidationRule rule, String pathPattern) {
        Pattern pattern = pathPatternToRegex(pathPattern);
        exceptions.computeIfAbsent(rule, k -> new HashSet<>()).add(pattern);
    }

    /**
     * Set justification for rule exceptions.
     *
     * @param rule Rule being excepted
     * @param justification Documented reason for exception
     */
    public void setJustification(ValidationRule rule, String justification) {
        justifications.put(rule, justification);
    }

    /**
     * Check if a violation is excepted.
     *
     * @param rule Rule that generated violation
     * @param location Violation location (JSON path)
     * @return true if excepted, false otherwise
     */
    public boolean isExcepted(ValidationRule rule, String location) {
        Set<Pattern> patterns = exceptions.get(rule);
        if (patterns == null) {
            return false;
        }

        return patterns.stream().anyMatch(p -> p.matcher(location).matches());
    }

    /**
     * Get justification for rule exception.
     *
     * @param rule Rule being excepted
     * @return Justification or null if not set
     */
    public String getJustification(ValidationRule rule) {
        return justifications.get(rule);
    }

    private Pattern pathPatternToRegex(String pathPattern) {
        // Convert /v1/health to paths\.\/v1\/health
        // Convert /v1/* to paths\.\/v1\/.*
        String regex = "paths\\." + pathPattern
            .replace("/", "\\/")
            .replace("*", ".*");
        return Pattern.compile(regex);
    }
}
```

### Exception Handler

```java
package org.acme.openapi.engine;

import org.acme.openapi.standards.ValidationContext;
import org.acme.openapi.violations.Violation;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Filters violations based on registered exceptions.
 */
public final class ExceptionHandler {

    /**
     * Filter violations, removing excepted ones.
     *
     * @param violations All violations found
     * @param context Validation context with exceptions
     * @return Filtered violations
     */
    public static List<Violation> filterExceptions(
            List<Violation> violations,
            ValidationContext context) {

        return violations.stream()
            .filter(v -> !isExcepted(v, context))
            .collect(Collectors.toList());
    }

    private static boolean isExcepted(Violation violation, ValidationContext context) {
        // Find rule that generated this violation
        return context.getRules().stream()
            .filter(rule -> rule.name().equals(violation.ruleName()))
            .anyMatch(rule -> context.isExcepted(rule, violation.location()));
    }
}
```

---

## Parser Integration

### OpenAPI Parser Wrapper

```java
package org.acme.openapi.parser;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Wrapper around Swagger Parser for loading OpenAPI specs.
 */
public final class OpenApiParser {

    private static final ParseOptions PARSE_OPTIONS = new ParseOptions();

    static {
        PARSE_OPTIONS.setResolve(true);  // Resolve $ref references
        PARSE_OPTIONS.setResolveFully(true);  // Fully expand all refs
    }

    /**
     * Parse OpenAPI spec from file path.
     *
     * @param specPath Path to YAML or JSON file
     * @return Parsed OpenAPI object
     * @throws OpenApiParseException if parsing fails
     */
    public static OpenAPI parse(String specPath) {
        SwaggerParseResult result = new OpenAPIV3Parser().readLocation(specPath, null, PARSE_OPTIONS);
        return validateAndReturn(result, specPath);
    }

    /**
     * Parse OpenAPI spec from classpath resource.
     *
     * @param resourcePath Classpath resource path
     * @return Parsed OpenAPI object
     * @throws OpenApiParseException if parsing fails
     */
    public static OpenAPI parseResource(String resourcePath) {
        try (InputStream is = OpenApiParser.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new OpenApiParseException("Resource not found: " + resourcePath);
            }

            String content = new String(is.readAllBytes());
            SwaggerParseResult result = new OpenAPIV3Parser().readContents(content, null, PARSE_OPTIONS);
            return validateAndReturn(result, resourcePath);
        } catch (Exception e) {
            throw new OpenApiParseException("Failed to parse resource: " + resourcePath, e);
        }
    }

    /**
     * Parse OpenAPI spec from URL.
     *
     * @param url URL to YAML or JSON spec
     * @return Parsed OpenAPI object
     * @throws OpenApiParseException if parsing fails
     */
    public static OpenAPI parseUrl(String url) {
        SwaggerParseResult result = new OpenAPIV3Parser().readLocation(url, null, PARSE_OPTIONS);
        return validateAndReturn(result, url);
    }

    private static OpenAPI validateAndReturn(SwaggerParseResult result, String source) {
        if (result.getMessages() != null && !result.getMessages().isEmpty()) {
            throw new OpenApiParseException(
                "Failed to parse OpenAPI spec from " + source + ": " +
                String.join(", ", result.getMessages())
            );
        }

        OpenAPI spec = result.getOpenAPI();
        if (spec == null) {
            throw new OpenApiParseException("No OpenAPI spec found in " + source);
        }

        return spec;
    }
}

/**
 * Exception thrown when OpenAPI spec cannot be parsed.
 */
class OpenApiParseException extends RuntimeException {
    public OpenApiParseException(String message) {
        super(message);
    }

    public OpenApiParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

---

## Testing Strategy

### Meta-Testing Approach

Test the validator by validating known-good and known-bad OpenAPI specs.

```java
package org.acme.openapi.rules;

import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.Test;

class CollectionPluralNounsRuleTest implements WithAssertions {

    @Test
    void shouldPassForPluralCollectionPaths() {
        // Valid spec with plural nouns
        assertThatNoException().isThrownBy(() ->
            OpenApiStandards.fromResource("/fixtures/valid-plural-nouns.yaml")
                .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                .validate()
        );
    }

    @Test
    void shouldFailForSingularCollectionPaths() {
        // Invalid spec with singular nouns
        assertThatThrownBy(() ->
            OpenApiStandards.fromResource("/fixtures/invalid-singular-nouns.yaml")
                .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                .validate()
        )
        .isInstanceOf(OpenApiValidationException.class)
        .hasMessageContaining("collectionsMustUsePluralNouns")
        .hasMessageContaining("/v1/user")
        .hasMessageContaining("Expected: /v1/users");
    }

    @Test
    void shouldDetectMultipleViolations() {
        var exception = catchThrowableOfType(() ->
            OpenApiStandards.fromResource("/fixtures/multiple-singular-paths.yaml")
                .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                .validate(),
            OpenApiValidationException.class
        );

        assertThat(exception.getViolations())
            .hasSize(3)
            .extracting("actualValue")
            .contains("/v1/user", "/v1/invoice", "/v1/product");
    }

    @Test
    void shouldRespectExceptions() {
        // Spec with singular path but exception applied
        assertThatNoException().isThrownBy(() ->
            OpenApiStandards.fromResource("/fixtures/invalid-singular-nouns.yaml")
                .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                    .except("/v1/user")
                    .withJustification("Legacy endpoint, will be fixed in v2")
                .validate()
        );
    }
}
```

### Property-Based Testing (jqwik)

Generate random invalid specs to ensure rules catch violations:

```java
package org.acme.openapi.rules;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import net.jqwik.api.*;
import org.acme.openapi.standards.OpenApiStandards;
import org.acme.openapi.violations.OpenApiValidationException;
import org.assertj.core.api.WithAssertions;

class CollectionPluralNounsRulePropertyTest implements WithAssertions {

    @Property
    void shouldDetectSingularPaths(@ForAll("singularPaths") String singularPath) {
        OpenAPI spec = createSpecWithPath(singularPath);

        assertThatThrownBy(() ->
            OpenApiStandards.from(spec)
                .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                .validate()
        ).isInstanceOf(OpenApiValidationException.class);
    }

    @Provide
    Arbitrary<String> singularPaths() {
        return Arbitraries.of(
            "/v1/user",
            "/v1/invoice",
            "/v1/product",
            "/v1/order",
            "/v1/customer",
            "/v2/payment",
            "/v2/subscription"
        );
    }

    @Property
    void shouldAcceptPluralPaths(@ForAll("pluralPaths") String pluralPath) {
        OpenAPI spec = createSpecWithPath(pluralPath);

        assertThatNoException().isThrownBy(() ->
            OpenApiStandards.from(spec)
                .checkResourceNaming()
                    .collectionsMustUsePluralNouns()
                .validate()
        );
    }

    @Provide
    Arbitrary<String> pluralPaths() {
        return Arbitraries.of(
            "/v1/users",
            "/v1/invoices",
            "/v1/products",
            "/v1/orders",
            "/v1/customers",
            "/v2/payments",
            "/v2/subscriptions"
        );
    }

    private OpenAPI createSpecWithPath(String path) {
        OpenAPI spec = new OpenAPI();
        Paths paths = new Paths();
        PathItem pathItem = new PathItem();
        // ... configure GET operation returning array
        paths.addPathItem(path, pathItem);
        spec.setPaths(paths);
        return spec;
    }
}
```

### Test Fixtures Structure

```
src/test/resources/fixtures/
├── valid/
│   ├── petstore-complete.yaml          # Fully compliant spec
│   ├── valid-plural-nouns.yaml         # Tests specific rule
│   ├── valid-security.yaml
│   └── valid-documentation.yaml
│
├── invalid/
│   ├── invalid-singular-nouns.yaml     # Known violations
│   ├── invalid-security.yaml
│   ├── invalid-missing-descriptions.yaml
│   └── multiple-violations.yaml        # Tests multiple rules
│
└── edge-cases/
    ├── empty-spec.yaml
    ├── minimal-valid.yaml
    └── deeply-nested-paths.yaml
```

---

## Extension Points

### Custom Rule Interface

Users can add organization-specific rules:

```java
// Simple custom rule
OpenApiStandards.from("api.yaml")
    .checkCustom(spec -> {
        if (!spec.getInfo().getTitle().startsWith("Acme")) {
            return List.of(new Violation(
                "titlePrefix",
                "API title must start with 'Acme'",
                "info.title",
                spec.getInfo().getTitle(),
                "Acme " + spec.getInfo().getTitle(),
                "Add organization prefix to title"
            ));
        }
        return List.of();
    })
    .validate();
```

### Reusable Custom Rule

```java
package com.acme.validation;

public class AcmeTitlePrefixRule implements ValidationRule {

    @Override
    public List<Violation> validate(OpenAPI spec) {
        String title = spec.getInfo().getTitle();

        if (!title.startsWith("Acme ")) {
            return List.of(new Violation(
                name(),
                description(),
                "info.title",
                title,
                "Acme " + title,
                "Prefix API title with 'Acme ' per organization standards"
            ));
        }

        return List.of();
    }

    @Override
    public String name() {
        return "acmeTitlePrefix";
    }

    @Override
    public String description() {
        return "API title MUST start with 'Acme ' prefix";
    }
}

// Usage
OpenApiStandards.from("api.yaml")
    .checkCustom(new AcmeTitlePrefixRule()::validate)
    .validate();
```

### Custom Checker Classes

Organizations can create domain-specific checker classes:

```java
package com.acme.validation;

public final class AcmeStandardsChecker {

    private final StandardsBuilder builder;
    private final ValidationContext context;

    public AcmeStandardsChecker(StandardsBuilder builder, ValidationContext context) {
        this.builder = builder;
        this.context = context;
    }

    public ExceptionalRule titleMustStartWithAcme() {
        ValidationRule rule = new AcmeTitlePrefixRule();
        context.addRule(rule);
        return new ExceptionalRule(builder, context, rule);
    }

    public ExceptionalRule contactEmailMustBeSupport() {
        ValidationRule rule = new ContactEmailRule("support@acme.com");
        context.addRule(rule);
        return new ExceptionalRule(builder, context, rule);
    }

    // ... more Acme-specific rules
}

// Extension method on StandardsBuilder
public class AcmeStandardsExtension {

    public static AcmeStandardsChecker checkAcmeStandards(StandardsBuilder builder) {
        // Access package-private ValidationContext via reflection or builder method
        return new AcmeStandardsChecker(builder, builder.getContext());
    }
}

// Usage with static import
import static com.acme.validation.AcmeStandardsExtension.checkAcmeStandards;

OpenApiStandards.from("api.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
    .checkAcmeStandards()
        .titleMustStartWithAcme()
        .contactEmailMustBeSupport()
    .validate();
```

---

## Implementation Roadmap

### Phase 1: Core Foundation (Weeks 1-3)

**Goal**: MVP with parser, engine, and basic rules

**Deliverables**:
1. ✅ Maven multi-module structure
2. ✅ OpenAPI parser wrapper (Swagger Parser integration)
3. ✅ Validation engine (rule registry, executor, violation collector)
4. ✅ Core API (OpenApiStandards, StandardsBuilder, ValidationContext)
5. ✅ Violation reporting (Violation record, formatter, exception)
6. ✅ 3-5 basic rules implemented:
   - `collectionsMustUsePluralNouns()`
   - `pathSegmentsMustUseKebabCase()`
   - `productionServersMustUseHttps()`
   - `allOperationsHaveDescriptions()`
   - `infoObjectComplete()`

**Success Criteria**:
```java
OpenApiStandards.from("api.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
    .checkSecurity()
        .productionServersMustUseHttps()
    .validate();  // Works and reports violations
```

---

### Phase 2: Complete Rule Set (Weeks 4-6)

**Goal**: Implement all manifesto rules

**Deliverables**:
1. ✅ All checker classes implemented:
   - ResourceNamingChecker
   - ResourceNestingChecker
   - VersioningChecker
   - SchemaChecker
   - HttpMethodChecker
   - StatusCodeChecker
   - ErrorFormatChecker
   - PaginationChecker
   - SecurityChecker
   - RateLimitChecker
   - CorsChecker
   - DocumentationChecker

2. ✅ All rules from manifesto (50+ rules total)
3. ✅ Comprehensive test coverage (meta-tests for all rules)
4. ✅ Test fixture library (valid/invalid specs)

**Success Criteria**:
- All manifesto rules testable via fluent API
- 90%+ code coverage
- Meta-tests validate rule correctness

---

### Phase 3: Exception Mechanism & Advanced Features (Weeks 7-8)

**Goal**: Exception handling, custom rules, performance optimization

**Deliverables**:
1. ✅ ExceptionalRule implementation
2. ✅ Exception handler with pattern matching
3. ✅ Justification documentation in reports
4. ✅ Custom rule support (`checkCustom()`)
5. ✅ Parallel rule execution optimization
6. ✅ Performance benchmarks (large specs, 1000+ paths)

**Success Criteria**:
```java
OpenApiStandards.from("api.yaml")
    .checkSecurity()
        .allEndpointsRequireAuthByDefault()
        .except("/health", "/metrics")
        .withJustification("Public monitoring endpoints")
    .checkCustom("orgRule", spec -> { ... })
    .validate();  // Respects exceptions, runs custom rules
```

---

### Phase 4: JUnit5 Integration & Documentation (Weeks 9-10)

**Goal**: JUnit5 extension, examples, documentation

**Deliverables**:
1. ✅ JUnit5 extension module (`openapi-standards-junit5`)
2. ✅ Annotation-based configuration:
   ```java
   @OpenApiSpec("api.yaml")
   @ValidateStandards(
       structural = true,
       operational = true,
       security = true,
       documentation = true
   )
   class ApiComplianceTest {
       // Automatic validation via extension
   }
   ```

3. ✅ Examples module with real-world usage
4. ✅ Complete JavaDoc for public API
5. ✅ README with quickstart guide
6. ✅ Integration with existing project CI/CD

**Success Criteria**:
- Annotation-driven validation works
- Examples demonstrate all features
- Documentation is complete and clear

---

## Appendix: Code Templates

### Minimal Test Template

```java
package org.acme.api;

import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

class ApiStandardsTest {

    @Test
    void shouldConformToStandards() {
        OpenApiStandards.from("src/main/resources/api.yaml")
            .checkResourceNaming()
                .collectionsMustUsePluralNouns()
            .checkSecurity()
                .productionServersMustUseHttps()
            .validate();
    }
}
```

### Comprehensive Test Template

```java
package org.acme.api;

import org.acme.openapi.standards.OpenApiStandards;
import org.junit.jupiter.api.Test;

class ComprehensiveApiStandardsTest {

    private static final String SPEC = "src/main/resources/api.yaml";

    @Test
    void shouldConformToStructuralStandards() {
        OpenApiStandards.from(SPEC)
            .checkResourceNaming()
                .collectionsMustUsePluralNouns()
                .pathSegmentsMustUseKebabCase()
            .checkResourceNesting()
                .maximumDepth(3)
            .checkVersioning()
                .pathsMustIncludeVersion()
            .checkSchemas()
                .noInlineSchemas()
                .allSchemasNamed()
            .validate();
    }

    @Test
    void shouldConformToOperationalStandards() {
        OpenApiStandards.from(SPEC)
            .checkHttpMethods()
                .getMustBeSafeAndIdempotent()
                .postCreationReturns201WithLocation()
            .checkStatusCodes()
                .use429ForRateLimiting()
            .checkPagination()
                .cursorPaginationIncludesNextCursor()
            .validate();
    }

    @Test
    void shouldConformToSecurityStandards() {
        OpenApiStandards.from(SPEC)
            .checkSecurity()
                .allEndpointsRequireAuthByDefault()
                .productionServersMustUseHttps()
                .except("/health", "/metrics")
                .withJustification("Public monitoring endpoints")
            .validate();
    }

    @Test
    void shouldConformToDocumentationStandards() {
        OpenApiStandards.from(SPEC)
            .checkDocumentation()
                .infoObjectComplete()
                .allOperationsHaveDescriptions()
                .allOperationsIncludeExamples()
            .validate();
    }
}
```

### Custom Rule Template

```java
package com.acme.validation;

import io.swagger.v3.oas.models.OpenAPI;
import org.acme.openapi.rules.ValidationRule;
import org.acme.openapi.violations.Violation;

import java.util.ArrayList;
import java.util.List;

public final class CustomOrganizationRule implements ValidationRule {

    @Override
    public List<Violation> validate(OpenAPI spec) {
        List<Violation> violations = new ArrayList<>();

        // 1. Extract what you need to validate
        String title = spec.getInfo().getTitle();

        // 2. Apply your validation logic
        if (!meetsOrganizationStandard(title)) {
            // 3. Create violation
            violations.add(new Violation(
                name(),
                description(),
                "info.title",  // JSON path
                title,  // actual
                "Expected format: Acme - {service}",  // expected
                "Update title to match organization format"  // suggestion
            ));
        }

        return violations;
    }

    @Override
    public String name() {
        return "organizationTitleFormat";
    }

    @Override
    public String description() {
        return "API title MUST follow organization format: 'Acme - {service}'";
    }

    private boolean meetsOrganizationStandard(String title) {
        return title.startsWith("Acme - ");
    }
}
```

---

**End of Design Document**

**Next Steps**: Begin Phase 1 implementation with core foundation.
