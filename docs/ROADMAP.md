# Project Roadmap

Consolidated view of completed foundations and active priorities for the OpenAPI Standards Validation Framework.

---

## ✅ Completed Milestones

| Milestone | Scope | Summary |
|-----------|-------|---------|
| **Validation Core** | `openapi-standards-core` | 81 validation rules across structural, OWASP schema bounds, operational, security/OAuth2, documentation, and advanced REST patterns, plus `ApiConvention.INDITEX` default profile and `ValidationScore` (`A+`–`D`). |
| **JUnit Extension** | `openapi-standards-junit5` | Annotation-driven `@OpenApiSpec` and `@ValidateStandards` extension with category selection and wildcard path exceptions. |
| **Reference Examples** | `openapi-standards-examples` | Compliant and anti-pattern E-Commerce & Petstore specs with runnable test suites. |
| **Bare Minimum Maven POMs** | All 3 modules + root `pom.xml` | Centralized all dependency/plugin versions and executions in root `pom.xml`; zero child POM boilerplate. |
| **JaCoCo Coverage Gates** | Root `pom.xml` | Global `prepare-agent`, `report`, and `check` enforcing **80% instruction** and **60% branch** coverage on `./mvnw verify`. |
| **`var` Adoption (Main)** | Core & JUnit5 | Adopted local variable type inference across main production sources where types are obvious from context. |

---

## 🚧 Active Priorities

### 1. Codebase Polish
- **Clean Code Pass**: Continue auditing validation rules to remove "what" comments in favor of descriptive helper methods and constants; keep only "why" rationale.
- **`var` Adoption (Tests — Optional)**: Extend `var` cleanup to `*Test.java` suites where it reduces boilerplate without hurting readability.

### 2. Validation Framework Enhancements
- **OpenAPI 3.1 Deepening**: Expand coverage for OpenAPI 3.1 JSON Schema features (e.g., `jsonSchemaDialect`, nullable type arrays).
- **Custom Rule Ergonomics**: Add reusable helper utilities for writing organization-specific `ValidationRule` implementations.
- **Reporting Enhancements**: Explore structured violation export formats (e.g., SARIF for GitHub Code Scanning).
