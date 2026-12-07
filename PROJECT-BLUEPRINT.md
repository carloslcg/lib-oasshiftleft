# Project Blueprint: OpenAPI Standards & SDK Framework

**Version**: 1.0.0
**Status**: Living Document
**Java Version**: 25 (with `--enable-preview`)

---

## 🎯 Project Identity & Mission

This project is a **TDD-driven framework** for enforcing OpenAPI standards and generating high-quality, manifesto-compliant SDKs. It shifts API quality left by validating specifications against a strict manifesto and generating code that implements modern, type-safe architectural patterns.

### Core Philosophy
- **Design-First**: The OpenAPI specification is the source of truth.
- **Railway-Oriented Programming (ROP)**: Errors are values, not control flow exceptions.
- **Bare Minimum Maven**: Minimal boilerplate in `pom.xml`, centralized configuration in the parent.
- **Empirical Validation**: 100% manifesto compliance verified through automated integration tests.

---

## 🏛️ Architectural Pillars

### 1. Railway-Oriented Programming (`Result<T>`)
The generated SDKs abandon legacy `throws Exception` patterns in favor of a **Sealed Result Type** architecture.

- **Sealed Interface**: `Result<T>` permits exactly 8 variants (Success, ValidationError, NotFound, etc.).
- **Exhaustive Pattern Matching**: Java 25 switch expressions ensure all error cases are handled at compile-time.
- **Functional Composition**: Support for `.map()`, `.flatMap()`, and `.recover()` chains.

### 2. Modern Java 25 Primitives
- **Records**: All data models and DTOs are immutable Java Records.
- **Sealed Types**: Used for results, error hierarchies, and polymorphic schemas.
- **Local Variable Type Inference**: `var` adoption for clear, concise code where types are obvious.

### 3. Manifesto-Aware Generation
The `ManifestoJavaGenerator` doesn't just generate code; it detects API patterns:
- **Rate Limiting**: Automatic extraction of `X-RateLimit-*` headers into `RateLimitInfo`.
- **ETags**: Native support for optimistic locking via `If-Match` / `If-None-Match`.
- **Pagination**: Detection of offset and cursor-based pagination query parameters.

---

## 📜 The OpenAPI Standards Manifesto

The project enforces **41 rules** across four critical categories to ensure API excellence:

| Category | Focus | Example Rule |
|----------|-------|--------------|
| **Structural** | URI & Schema Design | MUST use plural nouns for collections; kebab-case for paths. |
| **Operational** | HTTP Semantics | MUST return 201 Created with `Location` header for POSTs. |
| **Security** | Auth & HTTPS | MUST NOT include sensitive data in URLs; MUST enforce HTTPS. |
| **Documentation**| Metadata & Discovery | MUST have complete `info` object and `operationId` for every path. |

---

## 📦 Module Ecosystem

| Module | Responsibility |
|--------|----------------|
| `openapi-standards-core` | The engine: Fluent validation DSL (`OpenApiStandards`) and 59 validation rules. |
| `openapi-sdk-generator-core` | The generator: `ManifestoJavaGenerator` (`manifesto-java`), 9 pattern detectors, and Mustache templates for `Result<T>`. |
| `openapi-sdk-runtime-java` | The backbone: `ApiClient`, `Result<T>`, `ResultParser`, and ROP infrastructure. |
| `openapi-standards-junit5` | The extension: Annotation-driven validation (`@OpenApiSpec`, `@ValidateStandards`) in JUnit suites. |
| `openapi-standards-cli` | The interface: Standalone Picocli command-line tool for specification auditing. |
| `openapi-standards-examples` | The reference: Samples of compliant and non-compliant APIs. |

---

## 🛠️ Development Standards

### Workflow: TDD or Die
1. **Research**: Analyze the spec or bug.
2. **Red**: Add a failing test case (often a new `.yaml` fixture).
3. **Green**: Implement the pattern detector or template change.
4. **Refactor**: Apply `spotless:apply` and ensure coverage.

### Quality Gates
- **Formatting**: Google Java Format (AOSP style) enforced via `spotless-maven-plugin`.
- **Coverage**: instruction-level coverage **>80%** across all modules (tracked via JaCoCo).
- **Clean Code**: Zero redundant comments; logic expressed through descriptive naming.

### Maven Hygiene
- All versions and plugin configurations are managed in the **Root Parent POM**.
- Child modules must only declare dependencies without versions.
- All internal module references must use `${project.version}`.

---

## 🚀 Active Roadmaps

### Completed Foundations
- **POM Consolidation**: "Bare Minimum" Maven refactoring completed across root and all 6 child modules ([`docs/roadmap/pom-refactoring.md`](docs/roadmap/pom-refactoring.md)).
- **JaCoCo Coverage Gates**: 80% instruction / 60% branch thresholds enforced in root `pom.xml` ([`docs/roadmap/jacoco-integration.md`](docs/roadmap/jacoco-integration.md)).

### Phase 1: Polish & Refactor (Current)
- **`var` Adoption**: Main sources complete; optional test-suite pass remaining ([`docs/roadmap/var-adoption.md`](docs/roadmap/var-adoption.md)).
- **Comment Elimination**: Ongoing removal of "what" comments in favor of "why" and descriptive naming ([`docs/roadmap/clean-code.md`](docs/roadmap/clean-code.md)).

### Phase 2: Functional Expansion
- **SDK Production Readiness**: `pom.xml` generation template, real-world spec testing, and CLI generator ergonomics ([`docs/roadmap/sdk-next-steps.md`](docs/roadmap/sdk-next-steps.md)).
- **Multi-Language Support**: Porting the `Result<T>` pattern to TypeScript, Python, and Go.
- **Async/Reactive**: Introducing Project Loom (Virtual Threads) support for the runtime.
- **HATEOAS**: First-class runtime support for Link header navigation and discovery.

---

## 🔗 Key Documentation Index

- `README.md`: Unified project overview and quick start.
- `OPENAPI-STANDARDS-MANIFESTO.md`: Authoritative API design standards.
- `docs/RULES.md`: Complete catalog of all 59 implemented validation rules.
- `docs/design/result-type.md`: Technical deep-dive into ROP (`Result<T>`).
- `docs/project-status.md`: Current implementation progress and verification commands.
- `AGENTS.md`: Detailed guidance for AI assistants working in this repo.
- `docs/roadmap/clean-code.md`: Guidelines for the ongoing refactoring effort.
