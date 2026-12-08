# OAS<< — OpenAPI Shift-Left Validation Framework

[![Java Version](https://img.shields.io/badge/Java-25-blue.svg)](https://openjdk.java.net/)
[![Version](https://img.shields.io/badge/Version-1.0--SNAPSHOT-blue.svg)](pom.xml)
[![License: Unlicense](https://img.shields.io/badge/License-Unlicense-blue.svg)](UNLICENSE)

A **TDD-driven Java 25 framework** for enforcing OpenAPI 3.x design standards against the [OpenAPI Standards Manifesto](OPENAPI-STANDARDS-MANIFESTO.md) and the **Inditex API Convention (`ApiConvention.INDITEX`)**. Validate and score (`0–100`, `A+` to `D`) specifications against **81 implemented rules** using a fluent Java DSL or annotation-driven JUnit tests.

---

## 📦 Modules

| Module | Description | Documentation |
|--------|-------------|---------------|
| `oas-shift-left-core` | Fluent validation DSL (`OasShiftLeft` / `StandardsBuilder`), `ApiConvention`, `ValidationScore`, and 81 rules. | [README](oas-shift-left-core/README.md) |
| `oas-shift-left-junit` | Annotation-driven JUnit extension (`@OasSpec`, `@ValidateStandards` with `ApiConvention.INDITEX` default). | [README](oas-shift-left-junit/README.md) |
| `oas-shift-left-examples` | Compliant and non-compliant OpenAPI specs with runnable test suites. | [README](oas-shift-left-examples/README.md) |

---

## ⚙️ Requirements

- **Java 25** (with `--enable-preview`)
- **Maven 3.9+** (or the included `./mvnw` wrapper)

All dependency and plugin versions are managed centrally in the root [`pom.xml`](pom.xml).

---

## 🚀 Quick Start

### 1. Fluent Java API (`oas-shift-left-core`)

```java
import inditex.oasleft.standards.OasShiftLeft;

OasShiftLeft.from("path/to/openapi.yaml")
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

### 2. Declarative JUnit Annotations (`oas-shift-left-junit`)

```java
import inditex.oasleft.junit.OasSpec;
import inditex.oasleft.junit.ValidateStandards;
import org.junit.jupiter.api.Test;

@OasSpec("/petstore-api.yaml")
@ValidateStandards(structural = true, operational = true, security = true)
class ApiStandardsTest {

    @Test
    void apiConformsToManifesto() {
        // Validation executes automatically via OasShiftLeftExtension
    }
}
```

---

## 📖 Documentation

- **[Architecture & Design](docs/ARCHITECTURE.md)** — Philosophy, module map, validation engine design, and quality gates.
- **[OpenAPI Standards Manifesto](OPENAPI-STANDARDS-MANIFESTO.md)** — Authoritative API design standards.
- **[Complete Rule Reference](docs/RULES.md)** — All 81 implemented validation rules mapped to `StandardsBuilder`.
- **[Project Roadmap](docs/ROADMAP.md)** — Completed milestones and active priorities.
- **[AI Assistant Guide](AGENTS.md)** — Operational workflow and coding conventions.

---

## 🛠️ Development & Verification

```bash
# Full build, tests, Spotless check, and JaCoCo coverage gates
./mvnw verify

# Apply Google Java Format (AOSP style)
./mvnw spotless:apply
```

---

## 📄 License

This project is released into the public domain under the [Unlicense](UNLICENSE).
