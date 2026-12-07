# AGENTS.md - AI Assistant Guide

This document provides specialized operational guidelines and workflows for AI assistants (Gemini, Claude, etc.) working on this repository.

## 📖 Source of Truth
For comprehensive architectural context, module maps, as-built design decisions, and technical roadmaps, ALWAYS refer to:

- 👉 **[docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md)**
- 👉 **[docs/ROADMAP.md](./docs/ROADMAP.md)**

---

## 🛠️ Quick Start (Essential Commands)
- **Full Verification**: `./mvnw verify` (Mandatory before completing any task).
- **Format Code**: `./mvnw spotless:apply` (Mandatory after any Java change).
- **Compliance Check**: `./mvnw test -Dtest="*ComplianceTest" -pl openapi-sdk-generator-core`.
- **Dependency Audit**: `./mvnw dependency:tree`.

### Testing Requirements
- **Strict TDD**: Bugs must be reproduced with a failing test case before a fix is applied.
- **Fixture-Driven**: Use `.yaml` files in `src/test/resources/fixtures` to drive integration tests.
- **Coverage Gate**: Instruction-level coverage MUST remain **>80%** (verify via JaCoCo reports in `target/site/jacoco`).

---

## 🤖 AI Assistance Guidelines

1. **Surgical Edits**: Prefer targeted edits over full-file rewrites. Adhere strictly to the established "Google Java Format" (AOSP style).
2. **Zero Exceptions for Domain Logic**: All business and network errors MUST use the `Result<T>` sealed interface. Never use exceptions for expected failure states.
3. **Maven "Bare Minimum" Protocol**:
    - **No Versions in Children**: Never add a `<version>` tag to a dependency in a child module.
    - **Centralized Properties**: Define all versions in the Root Parent POM `<properties>` and `<dependencyManagement>` (`pom.xml` is the single source of truth for versions).
    - **Internal Sync**: Use `${project.version}` for all sibling module dependencies.
4. **Modern Java Enforcement**:
    - Use **Records** for all data-carrying classes.
    - Use **Sealed Interfaces** for hierarchical types.
    - Use **Exhaustive Switch** expressions for all `Result<T>` consumption.
    - Adhere to the **`var` Adoption Plan** for local variable type inference.
5. **Clean Code Mandate**:
    - Remove "what" comments (e.g., `// Set name`).
    - Use descriptive naming to make "how" comments unnecessary.
    - Keep "why" comments only for complex architectural justifications.
6. **Manifesto Compliance**: Before modifying validation logic, verify the rule definition in `OPENAPI-STANDARDS-MANIFESTO.md`.

---

## 🔗 Reference Index
- `docs/ARCHITECTURE.md`: Architecture, module map, and as-built design decisions.
- `OPENAPI-STANDARDS-MANIFESTO.md`: The authority on API design rules.
- `docs/RULES.md`: Complete catalog of all 59 implemented validation rules.
- `docs/ROADMAP.md`: Completed milestones and active priorities.
