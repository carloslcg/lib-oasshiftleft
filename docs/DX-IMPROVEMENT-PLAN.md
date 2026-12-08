# `OAS<<` Developer Experience (DX) Improvement Plan

This plan tracks prioritized developer-experience upgrades identified from our Principal DX Architecture review, implemented iteratively with TDD and verified via `./mvnw clean verify` (preserving >95% instruction and >80% branch coverage).

---

## Phase 1 — Eliminate P0 Footguns & Silent Failures

- [ ] **1.1 Fix Breaking-Change & Spec Access Ergonomics**
  - Add `StandardsBuilder.getSpec()` and fluent `detectBreakingChangesAgainst(String specPath)` / `detectBreakingChangesAgainstResource(String resourcePath)` / `detectBreakingChangesAgainst(OpenAPI oldSpec)`.
  - Ensure `README.md` fluent DSL snippet compiles verbatim.
- [ ] **1.2 Fail Fast on Silent Green Tests**
  - Throw `IllegalStateException` in `StandardsBuilder.validate()` / `validateMustOnly()` when zero validation and compatibility rules are registered.
  - Throw `IllegalStateException` when breaking-change rules are registered via `detectBreakingChanges()` without providing a baseline spec.
  - Reject `@ValidateOas(convention = ApiConvention.NONE)` when no category flags are enabled (avoiding silent no-op green tests).
- [ ] **1.3 Fix `OasParser` & `OasShiftLeftExtension.loadSpec()` Path / ClassLoader / `$ref` Handling**
  - Use `Thread.currentThread().getContextClassLoader()` (falling back to `OasParser.class.getClassLoader()`).
  - Resolve classpath resources via `URL.toExternalForm()` (`readLocation`) so relative external `$ref`s work.
  - Support `classpath:` / `file:` prefixes and check `Files.isRegularFile(Path.of(location))` before treating leading `/` as classpath (supporting absolute Unix file paths).
- [ ] **1.4 Make `StandardsBuilder.except(...)` Order-Independent**
  - Store global exceptions & justifications separately in `ValidationContext` so `.except("/health").withConvention(ApiConvention.INDITEX)` works regardless of registration order.
- [ ] **1.5 Fix `ValidationScore.Grade` Ordering & Single-Pass `score()`**
  - Order `ValidationScore.Grade` from lowest to highest (`D, C, B, A, A_PLUS`) so `Comparable` / AssertJ `isGreaterThanOrEqualTo(Grade.A)` works intuitively, and add `Grade.isAtLeast(Grade)`.
  - Compute `StandardsBuilder.score()` in a **single** rule execution pass instead of running the engine 3 times.
- [ ] **1.6 Fix `@ValidateOas` Class/Method Merging & JUnit Discovery**
  - Use JUnit's `AnnotationSupport.isAnnotated(...)` so class-level `@ValidateOas` recognizes `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory`, and inherited test methods.
  - Merge class-level `value`, `resolveReferences`, `except`, and `justification` into method-level `@ValidateOas` overrides.

---

## Phase 2 — High-Impact DX Upgrades (P1)

- [ ] **2.1 Supercharge `@ValidateOas` with `mustOnly`, `minGrade`, and `ParameterResolver`**
  - Add `boolean mustOnly() default false` and `ValidationScore.Grade minGrade() default ValidationScore.Grade.D` to `@ValidateOas`.
  - Implement JUnit `ParameterResolver` in `OasShiftLeftExtension` to inject `ValidationScore` and `OpenAPI` into `@ValidateOas` test methods.
- [ ] **2.2 Upgrade `ViolationFormatter` Terminal & JSON Output**
  - Add `RequirementLevel` to `Violation` (preserving backward-compatible constructors) and populate severity during rule execution.
  - Sort violations deterministically (`MUST` before `SHOULD`, then by rule name and location) instead of `HashMap` over `parallelStream`.
  - Include resolved spec source and `ValidationScore` (`Score: X / 100 (Grade Y)`) in failure headers.
  - Complete JSON escaping (control characters `< 0x20`, `\b`, `\f`) and include `score` / `grade` in JSON output.
- [ ] **2.3 Align `@ValidateOas(all = true)` with `ApiConvention.INDITEX`**
  - Ensure `all = true` applies the full `ApiConvention.INDITEX` suite (never weaker than zero-argument `@ValidateOas`).
- [ ] **2.4 Eliminate `.checkX()` Chaining Boilerplate**
  - Keep existing `.checkX()` methods working for backward compatibility while allowing direct rule chaining on `StandardsBuilder` without repeating no-op `.checkX()` calls.

---

## Phase 3 — API Polish (P2)

- [ ] **3.1 Enrich `OasValidationException`**
  - Expose `ValidationScore getScore()` on `OasValidationException` and document that it extends `AssertionError`.
- [ ] **3.2 Harmonize Rule Naming Aliases**
  - Add `StandardsBuilder.pathsMustIncludeVersion()` as a clear, consistent alias alongside `checkVersioning()`.
- [ ] **3.3 Update Documentation & Examples**
  - Sync `README.md`, `oas-shift-left-junit/README.md`, `oas-shift-left-examples`, `OPENAPI-STANDARDS-MANIFESTO.md`, `docs/RULES.md`, and `docs/ROADMAP.md`.
