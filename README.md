# OpenAPI Standards Validation Framework

[![Java Version](https://img.shields.io/badge/Java-25-blue.svg)](https://openjdk.java.net/)
[![Maven Central](https://img.shields.io/badge/Maven%20Central-1.0--SNAPSHOT-green.svg)](https://search.maven.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)
[![Tests](https://img.shields.io/badge/tests-250%20passing-brightgreen.svg)]()

A comprehensive OpenAPI 3.x specification validation framework that enforces REST API design standards and best practices. This framework helps teams build consistent, well-designed APIs by validating against **55 industry-standard rules** across **6 categories**.

## 📋 Table of Contents

- [Features](#-features)
- [Quick Start](#-quick-start)
- [Validation Rules](#-validation-rules)
- [Installation](#-installation)
- [Usage](#-usage)
- [Examples](#-examples)
- [Documentation](#-documentation)
- [Testing](#-testing)
- [Contributing](#-contributing)

## ✨ Features

### 🎯 Comprehensive Validation
- **55 validation rules** across 6 categories
- **250+ unit tests** ensuring reliability
- **OpenAPI 3.x** specification support
- **Fluent API** for easy integration

### 🔧 Multiple Integration Options
- **CLI Tool**: Standalone command-line validation
- **Maven Plugin**: Integrate into Maven builds
- **Java Library**: Programmatic API access

### 📊 Six Validation Phases

#### Phase 1: Structural Standards
- Resource naming conventions (plural, kebab-case)
- Resource nesting depth limits
- Schema definitions and consistency
- API versioning patterns
- Query parameter conventions

#### Phase 2: Operational Standards
- HTTP method semantics (GET, POST, PUT, PATCH, DELETE)
- Status code usage (200, 201, 404, 400, etc.)
- Error response formats (RFC 7807 Problem Details)
- Pagination patterns (offset, cursor, link-based)
- HTTP caching headers (Cache-Control, ETag)
- API deprecation standards (Sunset header)
- Content negotiation (Accept, Content-Type)
- Rate limiting headers

#### Phase 3: Documentation Standards
- Operation descriptions and summaries
- Parameter documentation
- Response examples
- Schema descriptions

#### Phase 4: Security Standards
- Authentication scheme definitions
- Security requirement documentation
- CORS header configuration
- OPTIONS method support

#### Phase 5: Advanced Standards
- Webhook security patterns
- Callback schema validation
- Filter parameter documentation

#### Phase 6: Advanced REST Patterns (NEW!)
- **HATEOAS/Hypermedia**: Link relations (RFC 8288), HAL format, pagination links
- **Idempotency**: Idempotency-Key headers, 409 Conflict responses, operation documentation
- **Bulk Operations**: Batch processing, request limits, 207 Multi-Status, per-item results

## 🚀 Quick Start

### Using the CLI Tool

```bash
# Build the standalone JAR
./mvnw clean package

# Run validation
java --enable-preview -jar openapi-standards.jar validate path/to/your/openapi.yaml
```

### Using Maven Plugin

```xml
<plugin>
    <groupId>org.acme</groupId>
    <artifactId>openapi-standards-maven-plugin</artifactId>
    <version>1.0-SNAPSHOT</version>
    <executions>
        <execution>
            <goals>
                <goal>validate</goal>
            </goals>
        </execution>
    </executions>
    <configuration>
        <specFile>${project.basedir}/src/main/resources/openapi.yaml</specFile>
        <failOnWarnings>true</failOnWarnings>
    </configuration>
</plugin>
```

### Using Java Library

```java
import org.acme.openapi.standards.OpenApiStandards;

OpenApiStandards.from("path/to/openapi.yaml")
    .checkResourceNaming()
        .usesPluralCollectionNames()
        .usesKebabCase()
    .checkHttpMethod()
        .postReturns201ForCreation()
    .checkHateoas()
        .includesLinkRelations()
    .validate();
```

## 📝 Validation Rules

### Summary by Phase

| Phase | Rules | Coverage |
|-------|-------|----------|
| Phase 1: Structural Standards | 15 rules | Resource naming, nesting, schemas, versioning, query params |
| Phase 2: Operational Standards | 20 rules | HTTP methods, status codes, errors, pagination, caching, rate limits |
| Phase 3: Documentation | 5 rules | Descriptions, examples, summaries |
| Phase 4: Security | 5 rules | Authentication, CORS, security schemes |
| Phase 5: Advanced | 10 rules | Webhooks, callbacks, filtering |
| Phase 6: Advanced REST | 10 rules | HATEOAS, idempotency, bulk operations |

### Key Rules Reference

| Rule | Description | Severity |
|------|-------------|----------|
| `usesPluralCollectionNames` | Collection endpoints use plural names | SHOULD |
| `usesKebabCase` | Resource paths use kebab-case | SHOULD |
| `postReturns201ForCreation` | POST returns 201 Created | SHOULD |
| `uses404ForNotFound` | 404 for missing resources | MUST |
| `errorResponsesFollowProblemDetails` | RFC 7807 error format | SHOULD |
| `includesLinkRelations` | Responses include HATEOAS links | SHOULD |
| `mutationOperationsIncludeIdempotencyKey` | Mutations support idempotency | SHOULD |
| `bulkOperationsSupported` | Collections support bulk operations | SHOULD |

**[See complete rule list →](docs/RULES.md)**

## 📦 Installation

### Requirements

- **Java 25** or later (with preview features enabled)
- **Maven 3.9+**

### Maven Dependency

```xml
<dependency>
    <groupId>org.acme</groupId>
    <artifactId>openapi-standards-core</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

## 💻 Usage

### CLI Tool

#### Basic Validation

```bash
java --enable-preview -jar openapi-standards.jar validate api-spec.yaml
```

#### With Custom Configuration

```bash
java --enable-preview -jar openapi-standards.jar validate \
    --spec api-spec.yaml \
    --disable resourceNaming,httpMethod \
    --max-nesting-depth 5 \
    --format json
```

### Maven Plugin

```xml
<configuration>
    <specFile>${project.basedir}/src/main/resources/openapi.yaml</specFile>
    <failOnWarnings>true</failOnWarnings>
    <disabledRules>
        <rule>resourceNaming</rule>
    </disabledRules>
    <maxNestingDepth>3</maxNestingDepth>
</configuration>
```

**[Maven Plugin Guide →](openapi-standards-maven-plugin/README.md)**

### Java Library API

#### Fluent API

```java
OpenApiStandards.from("api-spec.yaml")
    // Structural standards
    .checkResourceNaming()
        .usesPluralCollectionNames()
        .usesKebabCase()

    // Operational standards
    .checkHttpMethod()
        .postReturns201ForCreation()
        .getIsSafeAndIdempotent()

    .checkStatusCode()
        .uses404ForNotFound()

    // Advanced REST patterns
    .checkHateoas()
        .includesLinkRelations()
        .linksFollowRFC8288()

    .checkIdempotency()
        .mutationOperationsIncludeIdempotencyKey()

    .checkBulkOperations()
        .bulkOperationsSupported()

    .validate();
```

#### Exception Handling

```java
try {
    OpenApiStandards.from("api-spec.yaml")
        .checkResourceNaming()
        .usesPluralCollectionNames()
        .validate();
} catch (OpenApiValidationException e) {
    e.getViolations().forEach(violation -> {
        System.out.println("Rule: " + violation.ruleName());
        System.out.println("Location: " + violation.location());
        System.out.println("Problem: " + violation.actualValue());
        System.out.println("Expected: " + violation.expectedValue());
        System.out.println("Suggestion: " + violation.suggestion());
    });
}
```

#### Custom Rules

```java
OpenApiStandards.from("api-spec.yaml")
    .checkCustom("myCustomRule", openApi -> {
        List<Violation> violations = new ArrayList<>();
        // Your validation logic
        return violations;
    })
    .validate();
```

## 📚 Examples

### Example 1: E-Commerce API with HATEOAS

```yaml
paths:
  /products:
    get:
      summary: List products with pagination
      responses:
        '200':
          content:
            application/json:
              schema:
                type: object
                properties:
                  data:
                    type: array
                    items:
                      $ref: '#/components/schemas/Product'
                  links:
                    type: object
                    properties:
                      self:
                        $ref: '#/components/schemas/Link'
                      next:
                        $ref: '#/components/schemas/Link'

components:
  schemas:
    Link:
      type: object
      properties:
        rel:
          type: string
        href:
          type: string
          format: uri
```

### Example 2: Idempotent POST with Bulk Operations

```yaml
paths:
  /orders:
    post:
      summary: Create orders in bulk
      parameters:
        - name: Idempotency-Key
          in: header
          required: true
          schema:
            type: string
      requestBody:
        content:
          application/json:
            schema:
              type: array
              maxItems: 100
              items:
                $ref: '#/components/schemas/OrderRequest'
      responses:
        '201':
          description: All orders created
        '207':
          description: Partial success
          content:
            application/json:
              schema:
                type: object
                properties:
                  results:
                    type: array
                    items:
                      $ref: '#/components/schemas/OrderResult'
        '409':
          description: Duplicate idempotency key
        '413':
          description: Too many orders
```

**[More examples →](openapi-standards-examples/)**

## 🧪 Testing

### Run All Tests

```bash
./mvnw clean test
```

### Test Coverage

- **250+ unit tests** covering all validation rules
- **67 test OpenAPI specifications** for comprehensive scenarios
- **100% rule coverage** with positive and negative test cases

### Test Results

```
Tests run: 250, Failures: 0, Errors: 0, Skipped: 0
✅ Phase 1-5: 219 tests passing
✅ Phase 6: 31 tests passing
  - HATEOAS: 10 tests
  - Idempotency: 10 tests
  - Bulk Operations: 11 tests
```

## 📖 Documentation

- [Complete Rule Reference](docs/RULES.md) - All 55 validation rules documented
- [Maven Plugin Guide](openapi-standards-maven-plugin/README.md) - Maven integration
- [CLI Tool Guide](docs/CLI.md) - Command-line usage
- [API Documentation](docs/API.md) - Programmatic usage
- [Examples](openapi-standards-examples/) - Real-world API examples

## 🤝 Contributing

Contributions are welcome! Please see our [Contributing Guide](CONTRIBUTING.md) for details.

### Development Setup

```bash
# Clone repository
git clone https://github.com/yourorg/openapi-standards.git
cd openapi-standards

# Build project
./mvnw clean install

# Run tests
./mvnw test
```

## 📄 License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- OpenAPI Initiative for the OpenAPI Specification
- RFC 7807 (Problem Details for HTTP APIs)
- RFC 8288 (Web Linking / HATEOAS)
- Richardson Maturity Model for REST APIs

## 📞 Support

- **Issues**: [GitHub Issues](https://github.com/yourorg/openapi-standards/issues)
- **Discussions**: [GitHub Discussions](https://github.com/yourorg/openapi-standards/discussions)

---

**Made with ❤️ for building better APIs**
