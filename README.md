# OpenAPI Standards & SDK Framework

[![Java Version](https://img.shields.io/badge/Java-25-blue.svg)](https://openjdk.java.net/)
[![Version](https://img.shields.io/badge/Version-1.0--SNAPSHOT-blue.svg)](pom.xml)
[![License: Unlicense](https://img.shields.io/badge/License-Unlicense-blue.svg)](UNLICENSE)

A **TDD-driven Java 25 framework** for enforcing OpenAPI 3.x design standards and generating manifesto-compliant Java SDKs powered by **Railway-Oriented Programming (`Result<T>`)**.

---

## 📋 Table of Contents

- [Overview](#-overview)
- [Module Ecosystem](#-module-ecosystem)
- [Requirements](#-requirements)
- [Quick Start](#-quick-start)
- [Documentation Index](#-documentation-index)
- [Development & Verification](#-development--verification)
- [License](#-license)

---

## 🎯 Overview

This repository shifts API quality left around a single source of truth — the [OpenAPI Standards Manifesto](OPENAPI-STANDARDS-MANIFESTO.md) — across two tightly integrated capabilities:

1. **OpenAPI Standards Validation**: Validate OpenAPI 3.x specs against **59 implemented rules** (structural, operational, security, documentation, and advanced REST patterns including HATEOAS, idempotency, bulk operations, webhooks, and callbacks) via a fluent Java DSL, a JUnit extension, or a standalone CLI.
2. **Manifesto-Aware SDK Generation & Runtime**: Generate Java 25 SDKs using the custom `manifesto-java` OpenAPI Generator (immutable `record` models, pattern detection for rate limits / ETags / pagination / error schemas) backed by a type-safe sealed `Result<T>` runtime with zero exceptions for domain errors.

---

## 📦 Module Ecosystem

| Module | Artifact | Description | Documentation |
|--------|----------|-------------|---------------|
| **Standards Core** | `openapi-standards-core` | Fluent validation DSL (`OpenApiStandards`), rule engine, and 59 validation rules. | [README](openapi-standards-core/README.md) |
| **JUnit Extension** | `openapi-standards-junit5` | Annotation-driven JUnit integration (`@OpenApiSpec`, `@ValidateStandards`). | [README](openapi-standards-junit5/README.md) |
| **CLI Tool** | `openapi-standards-cli` | Standalone shaded JAR (`openapi-standards.jar`) with Text, JSON, and HTML reports. | [README](openapi-standards-cli/README.md) |
| **Examples** | `openapi-standards-examples` | Compliant and non-compliant OpenAPI specs with runnable test suites. | [README](openapi-standards-examples/README.md) |
| **SDK Generator** | `openapi-sdk-generator-core` | `ManifestoJavaGenerator` (`manifesto-java`), 9 pattern detectors, and Mustache templates. | [README](openapi-sdk-generator-core/README.md) |
| **SDK Runtime** | `openapi-sdk-runtime-java` | Sealed `Result<T>` (8 variants), `ResultParser`, `ApiClient`, retries, and rate-limit/ETag support. | [README](openapi-sdk-runtime-java/README.md) |

---

## ⚙️ Requirements

- **Java 25** (with `--enable-preview`)
- **Maven 3.9+** (or the included `./mvnw` wrapper)

All dependency and plugin versions are managed centrally in the root [`pom.xml`](pom.xml).

---

## 🚀 Quick Start

### 1. Validate with the Java Fluent API (`openapi-standards-core`)

```java
import org.acme.openapi.standards.OpenApiStandards;

OpenApiStandards.from("path/to/openapi.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
        .pathSegmentsMustUseKebabCase()
    .checkHttpMethods()
        .getMustBeSafeAndIdempotent()
        .postCreationReturns201WithLocation()
    .checkSecurity()
        .allEndpointsRequireAuthByDefault()
        .except("/health")
        .withJustification("Public health check endpoint")
    .checkHateoas()
        .includesLinkRelations()
    .validate();
```

### 2. Validate with JUnit Annotations (`openapi-standards-junit5`)

```java
import org.acme.openapi.junit5.OpenApiSpec;
import org.acme.openapi.junit5.ValidateStandards;
import org.junit.jupiter.api.Test;

@OpenApiSpec("/petstore-api.yaml")
@ValidateStandards(structural = true, operational = true, security = true)
class ApiStandardsTest {

    @Test
    void apiConformsToManifesto() {
        // Validation executes automatically via OpenApiStandardsExtension
    }
}
```

### 3. Validate with the CLI (`openapi-standards-cli`)

```bash
# Build the standalone shaded JAR
./mvnw clean package -pl openapi-standards-cli -am

# Run validation (text, json, or html)
java --enable-preview -jar openapi-standards-cli/target/openapi-standards.jar \
    validate path/to/openapi.yaml --format json --output report.json
```

### 4. Consume a Generated SDK (`openapi-sdk-runtime-java`)

Generated SDK methods return a sealed `Result<T>` instead of throwing domain exceptions:

```java
Result<User> result = usersApi.getUserById(userId);

String response = switch (result) {
    case Success(var user) -> "Found: " + user.email();
    case ValidationError err -> "Validation failed: " + err.fieldErrors();
    case AuthenticationError err -> "Unauthenticated: " + err.detail();
    case AuthorizationError err -> "Forbidden: " + err.detail();
    case NotFound err -> "Not found: " + err.detail();
    case RateLimitExceeded err -> "Rate limited, retry after: " + err.calculateWaitTime();
    case ServerError err -> "Server error (" + err.statusCode() + "): " + err.detail();
    case ClientError err -> "Client error (" + err.statusCode() + "): " + err.detail();
};
```

See [`openapi-sdk-generator-core/README.md`](openapi-sdk-generator-core/README.md) for SDK generation instructions.

---

## 📖 Documentation Index

### Living Reference
- [Project Blueprint](PROJECT-BLUEPRINT.md) — Architecture, philosophy, module map, and quality gates.
- [OpenAPI Standards Manifesto](OPENAPI-STANDARDS-MANIFESTO.md) — Authoritative API design standards.
- [Complete Rule Reference](docs/RULES.md) — All 59 implemented validation rules mapped to `StandardsBuilder`.
- [Project Status](docs/project-status.md) — Current implementation status and verification commands.
- [AI Assistant Guide](AGENTS.md) — Operational workflow and coding conventions.

### Design Documents
- [Sealed Result Type Design](docs/design/result-type.md) — Railway-Oriented Programming with `Result<T>` *(Implemented)*.
- [JUnit Extension Design](docs/design/junit5-extension.md) — Validation DSL and JUnit extension architecture *(Implemented)*.
- [SDK Generator Design](docs/design/sdk-generator.md) — `ManifestoJavaGenerator` and analyzer architecture *(Implemented; evolved to `Result<T>`)*.

### Roadmaps
- [SDK Next Steps](docs/roadmap/sdk-next-steps.md) — Prioritized gaps and multi-language plans.
- [Clean Code Plan](docs/roadmap/clean-code.md) — Comment elimination and naming improvements.
- [`var` Adoption Plan](docs/roadmap/var-adoption.md) — Local variable type inference rollout.
- [POM Refactoring Plan](docs/roadmap/pom-refactoring.md) — "Bare Minimum" Maven consolidation *(Completed)*.
- [JaCoCo Integration Plan](docs/roadmap/jacoco-integration.md) — Multi-module coverage gates *(Completed)*.

---

## 🛠️ Development & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage gates
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply

# Run SDK manifesto compliance tests only
./mvnw test -Dtest="*ComplianceTest" -pl openapi-sdk-generator-core
```

---

## 📄 License

This project is released into the public domain under the [Unlicense](UNLICENSE).
