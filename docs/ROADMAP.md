# Project Roadmap

Consolidated view of completed foundations and active priorities across all 6 modules.

---

## ✅ Completed Milestones

| Milestone | Scope | Summary |
|-----------|-------|---------|
| **Validation Core & CLI** | `openapi-standards-core`, `junit5`, `cli`, `examples` | 59 validation rules, `@OpenApiSpec`/`@ValidateStandards` extension, shaded Picocli CLI with Text/JSON/HTML formatters and `.openapi-standards.yaml` config. |
| **Sealed `Result<T>` Runtime** | `openapi-sdk-runtime-java` | 8-variant sealed `Result<T>` hierarchy, `ResultParser`, `ApiClient`, pluggable HTTP providers (JDK/OkHttp/Apache), retries, rate-limit & ETag support. |
| **Manifesto SDK Generator** | `openapi-sdk-generator-core` | `ManifestoJavaGenerator` (`manifesto-java`), 9 pattern detectors, Mustache templates for Java 25 records + `Result<T>`, compliance suites, and `CompilationTestUtil`. |
| **Bare Minimum Maven POMs** | All 6 modules + root `pom.xml` | Centralized all dependency/plugin versions and executions in root `pom.xml`; eliminated child POM boilerplate and version drift. |
| **JaCoCo Coverage Gates** | Root `pom.xml` | Global `prepare-agent`, `report`, and `check` enforcing **80% instruction** and **60% branch** coverage on `./mvnw verify`. |
| **`var` Adoption (Main)** | Core, Runtime, CLI, JUnit5 | Adopted local variable type inference across main production sources where types are obvious from context. |

---

## 🚧 Active Priorities

### 1. SDK Production Readiness (High Priority)
- **Generated Project Scaffolding**: Add `pom.xml` (and optional `README.md` / `.gitignore`) Mustache templates so generated SDKs build out of the box as standalone Maven projects.
- **Real-World Spec Validation**: Test `manifesto-java` against large, complex real-world specs (e.g., Stripe, GitHub) and fix edge-case template or compilation issues.
- **Generator Ergonomics**: Provide a simple CLI entry point or documented Maven archetype for generating SDKs without manual plugin boilerplate.

### 2. Codebase Polish (Ongoing)
- **Clean Code Pass**: Continue auditing rules and templates to remove "what" comments and keep only "why" rationale; prefer descriptive helper methods and constants.
- **`var` Adoption (Tests — Optional)**: Extend `var` cleanup to `*Test.java` and `*IT.java` suites where it reduces boilerplate without hurting readability.

### 3. Future Functional Expansion
- **Advanced OpenAPI Features**: Multipart/form-data file upload & download, OAuth2 token refresh flows, SSE/WebSocket support.
- **Async / Virtual Threads**: Explore Project Loom virtual-thread ergonomics for `openapi-sdk-runtime-java`.
- **HATEOAS Runtime Helpers**: First-class Link header / HAL navigation helpers in the runtime.
- **Multi-Language Generators**: Port the manifesto-aware `Result<T>` pattern to TypeScript, Python, and Go.
