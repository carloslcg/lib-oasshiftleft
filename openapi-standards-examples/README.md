# OpenAPI Standards Examples

Comprehensive real-world examples demonstrating OpenAPI standards validation with `openapi-standards-core` and `openapi-standards-junit5`.

## 📚 Table of Contents

- [Overview](#overview)
- [Example Specifications](#example-specifications)
- [Running the Examples](#running-the-examples)
- [Learning Path](#learning-path)
- [Rule Categories](#rule-categories)
- [Common Patterns](#common-patterns)
- [Anti-Patterns to Avoid](#anti-patterns-to-avoid)

## Overview

This module provides practical examples of OpenAPI specifications that demonstrate:

1. **Best Practices** - A complete e-commerce API following the manifesto standards
2. **Anti-Patterns** - Common violations and how to fix them
3. **Test Examples** - Comprehensive JUnit test suites (`EcommerceApiExampleTest`, `PetstoreApiStandardsTest`, `JUnit5ExtensionExampleTest`)
4. **Learning Resources** - Understanding each rule category with real examples

## Example Specifications

### 1. Complete E-Commerce API (`ecommerce-api-complete.yaml`)

**Purpose**: Production-ready API specification following all standards

**Features**:
- ✅ RESTful resource design (products, orders, customers)
- ✅ Proper HTTP method semantics (GET, POST, PUT, PATCH, DELETE)
- ✅ Comprehensive error handling with consistent format
- ✅ Pagination with limit/offset and Link headers
- ✅ Rate limiting with X-RateLimit-* headers
- ✅ Caching with ETag and Cache-Control
- ✅ Security (OAuth2 + API Key)
- ✅ Webhooks with authentication
- ✅ Callbacks for async operations
- ✅ Filter parameters with documentation
- ✅ Complete documentation (descriptions, examples)
- ✅ Schema definitions with validation constraints

**API Endpoints**:
```
GET    /products              - List products (paginated, filterable)
POST   /products              - Create product
GET    /products/{productId}  - Get product details
PUT    /products/{productId}  - Update product
PATCH  /products/{productId}  - Partially update product
DELETE /products/{productId}  - Delete product
GET    /products/{productId}/reviews - List product reviews

GET    /orders                - List orders (paginated)
POST   /orders                - Create order (with callback)
GET    /orders/{orderId}      - Get order details

GET    /customers             - List customers
GET    /customers/{customerId} - Get customer details

Webhooks:
  orderCreated         - Triggered when new order placed
  inventoryLowStock    - Triggered when inventory low
```

**Usage Example**:
```java
OpenApiStandards.fromResource("/ecommerce-api-complete.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
        .pathSegmentsMustUseKebabCase()
    .checkVersioning()
    .checkSecurity()
        .allEndpointsRequireAuthByDefault()
    .checkPagination()
        .collectionsSupportPagination()
    .checkWebhook()
        .webhookSecurityValidation()
    .validate(); // Zero violations! ✅
```

### 2. Violations Example (`ecommerce-api-violations.yaml`)

**Purpose**: Anti-pattern examples showing common mistakes

**Demonstrates**:
- ❌ Non-plural collection paths (`/product` instead of `/products`)
- ❌ Missing security requirements
- ❌ Missing pagination parameters
- ❌ Missing documentation (descriptions, examples)
- ❌ Improper HTTP method usage (POST on singular resource)
- ❌ Missing error responses (401, 404, 500)
- ❌ Overly nested resources (>3 levels)
- ❌ Non-RESTful action paths (`/doCalculation`)
- ❌ Missing cache headers
- ❌ Missing rate limiting headers
- ❌ Webhooks without security
- ❌ Callbacks without schemas
- ❌ Filter parameters without descriptions
- ❌ Inconsistent error formats

**Usage Example**:
```java
List<Violation> violations = OpenApiStandards.fromResource("/ecommerce-api-violations.yaml")
    .checkResourceNaming()
        .collectionsMustUsePluralNouns()
    .checkSecurity()
        .allEndpointsRequireAuthByDefault()
    .getViolations();

// Result: Violations list showing what to fix
```

### 3. Petstore API (`petstore-api.yaml`)

**Purpose**: Classic Swagger Petstore example with comprehensive standards

**Use Case**: Reference implementation for learning OpenAPI basics with proper standards

## Running the Examples

### Prerequisites

- Java 25 with preview features
- Maven 3.9+

### Run All Tests

```bash
./mvnw test -pl openapi-standards-examples
```

### Run Specific Example Test

```bash
# Run comprehensive example test
./mvnw test -pl openapi-standards-examples -Dtest=EcommerceApiExampleTest

# Run petstore example
./mvnw test -pl openapi-standards-examples -Dtest=PetstoreApiStandardsTest

# Run JUnit extension example
./mvnw test -pl openapi-standards-examples -Dtest=JUnit5ExtensionExampleTest
```

### Test Output

The tests will show:
1. **Zero violations** for complete API
2. **Detailed violation reports** for anti-pattern examples
3. **Phase-by-phase validation** (Phases 1-5)
4. **Specific violation examples** with fixes

Example output:
```
=== Anti-Pattern Violations Detected ===
Total violations: 27

❌ [collectionPathsPlural] Collection endpoints MUST use plural nouns
   Location: /product
   Problem: Collection path uses singular form 'product'
   Fix: Change path to '/products' (plural form)

❌ [securityRequirementsDefined] All operations MUST require authentication
   Location: global
   Problem: No global or operation-level security requirements
   Fix: Add security: [oauth2: []] or security: [apiKey: []]
```

## Learning Path

### Step 1: Understand the Complete API

1. Open `ecommerce-api-complete.yaml`
2. Review the structure:
   - Info section with comprehensive metadata
   - Server definitions
   - Global security requirements
   - RESTful path structure
   - Proper HTTP methods
   - Comprehensive schemas
   - Webhooks and callbacks

### Step 2: Study the Violations

1. Open `ecommerce-api-violations.yaml`
2. Compare with complete API
3. Identify differences and violations
4. Read inline comments explaining each violation

### Step 3: Run the Tests

1. Execute `EcommerceApiExampleTest`
2. Review console output showing violations
3. Understand how each rule catches problems
4. See suggested fixes for violations

### Step 4: Apply to Your API

1. Copy patterns from `ecommerce-api-complete.yaml`
2. Validate your API using the framework
3. Fix violations based on suggestions
4. Iterate until zero violations

## Rule Categories

### Phase 1: Structural Standards (10 rules)

**Resource Naming & Organization**
- ✅ Collection paths use plural nouns (`/products` not `/product`)
- ✅ Paths follow REST conventions (no verbs in paths)
- ✅ Resource nesting depth ≤ 3 levels
- ✅ Query parameters use camelCase
- ✅ Pagination parameters consistent (limit/offset)

**Schema Standards**
- ✅ Schemas defined in components (reusable)
- ✅ Schema properties have descriptions
- ✅ Date/time fields use proper format

**Versioning**
- ✅ Version in URL path (`/v1/`, `/v2/`)
- ✅ Consistent versioning strategy

**Example from Complete API**:
```yaml
paths:
  /products:  # ✅ Plural collection path
    get:
      parameters:
        - name: minPrice  # ✅ camelCase query param
          description: Filter by minimum price  # ✅ Documented
      responses:
        '200':
          content:
            application/json:
              schema:
                type: array
                items:
                  $ref: '#/components/schemas/Product'  # ✅ Component reference
```

### Phase 2: Operational Standards (8 rules)

**HTTP Methods**
- ✅ GET for retrieval, POST for creation, PUT for full update, PATCH for partial, DELETE for removal
- ✅ POST returns 201 with Location header
- ✅ DELETE returns 204 with no content

**Status Codes**
- ✅ Appropriate status codes (200, 201, 204, 400, 401, 403, 404, 409, 422, 429, 500)
- ✅ Success responses use correct codes
- ✅ Error responses have consistent format

**Example from Complete API**:
```yaml
post:
  responses:
    '201':  # ✅ POST returns 201
      headers:
        Location:  # ✅ Location header for new resource
          schema:
            type: string
            format: uri
    '400':
      $ref: '#/components/responses/BadRequest'  # ✅ Consistent error format
    '401':
      $ref: '#/components/responses/Unauthorized'
```

### Phase 3: Documentation Standards (5 rules)

- ✅ All operations have descriptions
- ✅ All parameters have descriptions
- ✅ All request bodies have descriptions
- ✅ All responses have descriptions
- ✅ Schemas have examples

**Example from Complete API**:
```yaml
parameters:
  - name: category
    in: query
    description: |  # ✅ Clear description
      Filter by product category. Supports exact match only.
    schema:
      type: string
      enum: [electronics, clothing, books]
    example: electronics  # ✅ Example provided
```

### Phase 4: Operational Excellence (14 rules)

**Pagination**
- ✅ Collection endpoints have limit/offset parameters
- ✅ Responses include X-Total-Count and Link headers

**Caching**
- ✅ Cacheable responses have Cache-Control headers
- ✅ Support conditional requests (ETag, Last-Modified)

**Rate Limiting**
- ✅ Responses include X-RateLimit-* headers
- ✅ 429 responses have Retry-After header

**Content Negotiation**
- ✅ Support multiple content types where applicable
- ✅ Correct Content-Type headers

**Deprecation**
- ✅ Deprecated operations documented
- ✅ Sunset dates provided

**Example from Complete API**:
```yaml
get:
  responses:
    '200':
      headers:
        X-Total-Count:  # ✅ Pagination header
          schema:
            type: integer
        Link:  # ✅ Pagination links
          schema:
            type: string
        X-RateLimit-Limit:  # ✅ Rate limiting
          schema:
            type: integer
        Cache-Control:  # ✅ Caching
          schema:
            type: string
        ETag:  # ✅ Conditional requests
          schema:
            type: string
```

### Phase 4: Security Standards (5 rules)

- ✅ Global or operation-level security requirements
- ✅ 401 responses include WWW-Authenticate header
- ✅ CORS headers documented (when applicable)
- ✅ Security schemes properly defined
- ✅ OAuth2 scopes documented

**Example from Complete API**:
```yaml
security:  # ✅ Global security requirement
  - oauth2: []
  - apiKey: []

components:
  securitySchemes:
    oauth2:
      type: oauth2
      flows:
        authorizationCode:
          scopes:  # ✅ Documented scopes
            products:read: Read access to products
            products:write: Write access to products
```

### Phase 5: Advanced Features (3 rules)

**Webhooks (OpenAPI 3.1+)**
- ✅ Webhooks require authentication

**Callbacks (OpenAPI 3.0+)**
- ✅ Callback request/response bodies have schemas

**Filtering**
- ✅ Filter parameters have descriptions

**Example from Complete API**:
```yaml
webhooks:
  orderCreated:
    post:
      security:  # ✅ Webhook authentication
        - apiKey: []
      requestBody:
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/Order'  # ✅ Webhook schema

callbacks:
  orderStatusUpdate:
    '{$request.body#/callbackUrl}':
      post:
        security:  # ✅ Callback authentication
          - apiKey: []
        requestBody:
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/OrderStatusCallback'  # ✅ Callback schema
```

## Common Patterns

### Pattern 1: Paginated Collection

```yaml
/products:
  get:
    parameters:
      - name: limit
        in: query
        description: Maximum items to return
        schema:
          type: integer
          minimum: 1
          maximum: 100
          default: 20
      - name: offset
        in: query
        description: Number of items to skip
        schema:
          type: integer
          minimum: 0
          default: 0
    responses:
      '200':
        headers:
          X-Total-Count:
            description: Total items matching query
            schema:
              type: integer
          Link:
            description: Pagination links (first, prev, next, last)
            schema:
              type: string
        content:
          application/json:
            schema:
              type: array
              items:
                $ref: '#/components/schemas/Product'
```

### Pattern 2: CRUD Operations

```yaml
/products:
  post:  # CREATE
    responses:
      '201':
        headers:
          Location:
            schema:
              type: string
              format: uri

/products/{productId}:
  get:    # READ
    responses:
      '200':
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/Product'

  put:    # UPDATE (full replacement)
    responses:
      '200':
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/Product'

  patch:  # UPDATE (partial)
    responses:
      '200':
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/Product'

  delete: # DELETE
    responses:
      '204':
        description: Deleted successfully (no content)
```

### Pattern 3: Consistent Error Format

```yaml
components:
  schemas:
    Error:
      type: object
      required:
        - code
        - message
      properties:
        code:
          type: string
          description: Machine-readable error code
        message:
          type: string
          description: Human-readable message
        details:
          type: array
          items:
            type: object
            properties:
              field:
                type: string
              reason:
                type: string
        traceId:
          type: string
          description: Unique trace ID for debugging

  responses:
    BadRequest:
      description: Invalid request
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/Error'
```

### Pattern 4: Filterable Collection

```yaml
/products:
  get:
    parameters:
      - name: category
        in: query
        description: |
          Filter by product category. Supports exact match only.
        schema:
          type: string
          enum: [electronics, clothing, books]
      - name: minPrice
        in: query
        description: |
          Filter products with price >= this value (in USD)
        schema:
          type: number
          minimum: 0
      - name: inStock
        in: query
        description: |
          Filter by stock availability. True returns in-stock only.
        schema:
          type: boolean
```

## Anti-Patterns to Avoid

### ❌ Anti-Pattern 1: Singular Collection Path

**Wrong**:
```yaml
/product:  # ❌ Singular
  get:
    ...
```

**Right**:
```yaml
/products:  # ✅ Plural
  get:
    ...
```

### ❌ Anti-Pattern 2: Missing Pagination

**Wrong**:
```yaml
/orders:
  get:
    responses:
      '200':
        content:
          application/json:
            schema:
              type: array  # ❌ Could return millions of records!
              items:
                $ref: '#/components/schemas/Order'
```

**Right**:
```yaml
/orders:
  get:
    parameters:
      - name: limit
        in: query
        schema:
          type: integer
          default: 20
      - name: offset
        in: query
        schema:
          type: integer
          default: 0
    responses:
      '200':
        headers:
          X-Total-Count:
            schema:
              type: integer
          Link:
            schema:
              type: string
```

### ❌ Anti-Pattern 3: Missing Security

**Wrong**:
```yaml
openapi: 3.1.0
# ❌ No security defined

paths:
  /customers:  # ❌ Sensitive data without authentication
    get:
      ...
```

**Right**:
```yaml
openapi: 3.1.0

security:  # ✅ Global security requirement
  - oauth2: []

paths:
  /customers:
    get:
      ...
```

### ❌ Anti-Pattern 4: Webhook Without Security

**Wrong**:
```yaml
webhooks:
  orderCreated:
    post:
      # ❌ No security requirement
      requestBody:
        content:
          application/json:
            schema: {}  # ❌ No schema either!
```

**Right**:
```yaml
webhooks:
  orderCreated:
    post:
      security:  # ✅ Authentication required
        - apiKey: []
      requestBody:
        content:
          application/json:
            schema:  # ✅ Schema defined
              $ref: '#/components/schemas/Order'
```

### ❌ Anti-Pattern 5: Undocumented Filter Parameters

**Wrong**:
```yaml
parameters:
  - name: category
    in: query
    # ❌ No description
    schema:
      type: string
```

**Right**:
```yaml
parameters:
  - name: category
    in: query
    description: |  # ✅ Clear description
      Filter by product category. Supports exact match.
      Valid values: electronics, clothing, books, home, sports
    schema:
      type: string
      enum: [electronics, clothing, books, home, sports]
```

## Next Steps

1. **Explore the Examples**: Review both YAML files side-by-side
2. **Run the Tests**: Execute `EcommerceApiExampleTest` to see validation in action
3. **Validate Your API**: Apply the framework to your own OpenAPI specifications
4. **Iterate and Improve**: Fix violations until you achieve zero violations

## Resources

- [Main README](../README.md) - Unified framework overview
- [Complete Rule Reference](../docs/RULES.md) - All 59 implemented validation rules
- [OpenAPI Standards Manifesto](../OPENAPI-STANDARDS-MANIFESTO.md) - Authoritative API design rules
- [OpenAPI Specification](https://spec.openapis.org/) - Official OpenAPI docs

## Questions or Issues?

- Open an issue in the repository
- Review the test cases for detailed examples
- Check the main documentation for rule explanations
