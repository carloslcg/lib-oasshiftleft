# Clean Code Plan: Comment Elimination & Meaningful Naming

**Status**: 🚧 In Progress (Phases 2–3 substantially complete in `StandardsBuilder.java` and `ManifestoJavaGenerator.java`)
**Goal**: Improve code readability and maintainability by removing redundant comments and replacing necessary ones with descriptive naming, following "Clean Code" principles.

## 🎯 Objectives
1.  **Eliminate Redundancy**: Remove comments that simply repeat what the code already says (e.g., Javadoc that mirrors the method name).
2.  **Self-Documenting Code**: Replace comments that explain "what" or "how" with better class, method, and variable names.
3.  **Remove Visual Noise**: Eliminate large banner-style comments and section markers that clutter the file.
4.  **Consolidate Intent**: Keep only "Why" comments (rationale) or complex algorithmic explanations that cannot be simplified further.

---

## 🔍 Identified Areas for Improvement

### 1. Grouping Markers & Visual Noise
**Current State**: Large ASCII art/line banners in `StandardsBuilder.java`.
```java
// ═══════════════════════════════════════════════════════════
// Structural Standards - Resource Naming
// ═══════════════════════════════════════════════════════════
```
**Plan**: Remove these banners. Use private helper methods or dedicated rule-provider classes if logical grouping is needed.

### 2. Redundant Javadoc
**Current State**: Methods where Javadoc adds zero value over the signature.
```java
/**
 * Begin security validation checks (grouping method for fluent API).
 * @return this builder for fluent rule chaining
 */
public StandardsBuilder checkSecurity() { ... }
```
**Plan**: Remove Javadoc for simple fluent "entry" methods where the name `checkSecurity()` is self-explanatory.

### 3. Internal Logic Comments
**Current State**: Comments explaining the next few lines of code.
```java
// Set generator metadata
outputFolder = "generated-code/manifesto-java";
// Configure for Java 25
sourceFolder = "src/main/java";
```
**Plan**: Extract these into well-named private methods: `configureOutputPaths()` and `configureJavaVersion()`.

### 4. Parameter and Variable Naming
**Current State**: Generic names like `objs` or `modelMap`.
```java
public ModelsMap postProcessModels(ModelsMap objs) { ... }
```
**Plan**: Rename to `allModels` or `modelsContext` to better reflect the purpose.

---

## 🛠️ Implementation Strategy

### Phase 1: Global Cleanup (Noise Reduction)
- Audit all modules for "TODO" comments and either implement or track them in the issue tracker.
- Remove banner-style separators from all classes.

### Phase 2: Refactoring `openapi-standards-core`
- **Target**: `StandardsBuilder.java`
- Remove redundant Javadoc from the 20+ `checkX()` methods.
- Audit `ExceptionalRule.java` for naming clarity.

### Phase 3: Refactoring `openapi-sdk-generator-core`
- **Target**: `ManifestoJavaGenerator.java`
- Extract blocks of code in the constructor and `processOpts()` into private methods named by intent.
- Improve naming in `postProcessModels` loop.

### Phase 4: Audit Validation Rules
- Check `org.acme.openapi.rules.*` for comments explaining regex or complex predicates.
- Replace with descriptive constant names (e.g., `KEBAB_CASE_PATTERN`).

---

## 🧪 Verification Plan
1.  **Code Review**: Peer review of the "after" state to ensure readability hasn't decreased.
2.  **Compilation**: Ensure no functional changes were introduced.
3.  **Coverage**: Verify JaCoCo coverage remains >80% (refactoring can sometimes hide branches if not careful).

---

## 🔄 Rollback Strategy
- This is a non-functional refactor; standard `git restore` applies.
