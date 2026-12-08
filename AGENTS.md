# AGENTS.md - AI Assistant Guide

This document provides operational guidelines and workflows for AI assistants working on this repository.

## 📖 Source of Truth
For comprehensive architectural context, module maps, as-built design decisions, and roadmaps, ALWAYS refer to:

- 👉 **[docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md)**
- 👉 **[docs/ROADMAP.md](./docs/ROADMAP.md)**

---

## 🛠️ Quick Start (Essential Commands)
- **Full Verification**: `./mvnw verify` (Mandatory before completing any task).
- **Format Code**: `./mvnw spotless:apply` (Mandatory after any Java change).
- **Dependency Audit**: `./mvnw dependency:tree`.

### Testing Requirements
- **Strict TDD**: Bugs must be reproduced with a failing test case before a fix is applied.
- **Fixture-Driven**: Use `.yaml` files in `src/test/resources/fixtures` to drive rule tests.
- **Coverage Gate**: Instruction-level coverage MUST remain **>80%** and branch coverage **>60%** (verified via JaCoCo in `./mvnw verify`).

---

## 🤖 AI Assistance Guidelines

1. **Surgical Edits**: Prefer targeted edits over full-file rewrites. Adhere strictly to Google Java Format (AOSP style).
2. **Maven "Bare Minimum" Protocol**:
   - **No Versions in Children**: Never add a `<version>` tag to a dependency in a child module.
   - **Centralized Properties**: Define all versions in the Root Parent POM `<properties>` and `<dependencyManagement>` (`pom.xml` is the single source of truth).
   - **Internal Sync**: Use `${project.version}` for all sibling module dependencies.
3. **Modern Java Enforcement**:
   - Use **Records** for data-carrying classes (e.g., `Violation`).
   - Use **Sealed Interfaces** / pattern matching where hierarchical types apply.
   - Use `var` for local variables where the type is obvious from context.
   - **Never Use FQDNs in Code**: Always add explicit `import` (or `import static`) statements instead of inline fully qualified class names (e.g., use `List.of(...)` with `import java.util.List;`, never `java.util.List.of(...)`).
   - **Use `System.Logger` for Output**: Always use `System.getLogger(...)` (`System.Logger`) with `import static java.lang.System.Logger.Level;` (using `Level.INFO`, etc.) instead of `System.out.println(...)` or `IO.println(...)` for logging/output.
4. **Clean Code Mandate**:
   - Remove "what" comments (e.g., `// Set name`).
   - Use descriptive naming to make "how" comments unnecessary.
   - Keep "why" comments only for non-obvious rationale.
5. **Manifesto Compliance**: Before modifying validation logic, verify the rule definition in `OPENAPI-STANDARDS-MANIFESTO.md` and keep `docs/RULES.md` in sync.

---

## 🔗 Reference Index
- `docs/ARCHITECTURE.md`: Architecture, module map, and as-built design decisions.
- `OPENAPI-STANDARDS-MANIFESTO.md`: The authority on API design rules.
- `docs/RULES.md`: Complete catalog of all 81 implemented validation rules.
- `docs/ROADMAP.md`: Completed milestones and active priorities.
