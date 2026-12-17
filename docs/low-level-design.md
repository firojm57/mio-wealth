# Low-Level Design & Component Internals

This document provides a detailed code-level breakdown of the Spring Boot backend architecture, Schema-per-Tenant multi-tenancy routing, design patterns, package organization, class dependencies, and error handling mechanics.

---

## 1. Package Organization & Layered Architecture

The application strictly enforces a four-tier clean architecture pattern augmented with an enterprise multi-tenancy routing subsystem:

1. **Presentation / Web Layer (`controller`)**: Exposes REST endpoints, validates input DTOs, and returns standard HTTP status envelopes without leaking UI presentation formatting.
2. **Business Service Layer (`service`)**: Contains domain logic behind clean Java interfaces, with concrete implementations separated into `service.*.impl`. Operates purely on tenant-scoped data without manual `userId` passing.
3. **Multi-Tenancy Subsystem (`multitenancy`)**: Intercepts requests, resolves the active tenant schema from ThreadLocal context, dynamically switches PostgreSQL `search_path`, and provisions new tenant schemas via Flyway.
4. **Data Persistence Layer (`repository` & `model`)**: Spring Data JPA repositories interfacing with JPA entity models mapped to relational tables.
5. **Data Transfer Objects (`vo`)**: Strongly-typed request/response models preventing database entity leakage across the API boundary.

```mermaid
graph TD
    subgraph WebLayer["1. Presentation Layer (controller)"]
        AC["AuthController"]
        BC["BalanceController"]
        IC["InvestmentController"]
        CC["CategoryController"]
        UC["UserController"]
        SC["SpaController"]
    end

    subgraph MultiTenancyCore["2. Multi-Tenancy Core (multitenancy)"]
        TC["TenantContext<br/>(ThreadLocal tenant ID)"]
        TIR["TenantIdentifierResolver<br/>(Hibernate Tenant Resolver)"]
        MCP["SchemaMultiTenantConnectionProvider<br/>(search_path Router)"]
        TPS["TenantProvisioningService<br/>(Flyway Tenant Migration Runner)"]
    end

    subgraph ServiceContracts["3. Business Service Contracts (service)"]
        AS["AuthService"]
        PS["PortfolioService"]
        AtS["AssetService"]
        LS["LiabilityService"]
        IS["InvestmentService"]
        CS["CategoryService"]
        UPS["UserProfileService"]
    end

    subgraph ServiceImpls["4. Service Implementations (service.*.impl)"]
        ASI["AuthServiceImpl"]
        PSI["PortfolioServiceImpl"]
        AtSI["AssetServiceImpl"]
        LSI["LiabilityServiceImpl"]
        ISI["InvestmentServiceImpl"]
        CSI["CategoryServiceImpl"]
        UPSI["UserProfileServiceImpl"]
    end

    subgraph DataAccess["5. Persistence Layer (repository)"]
        UR["UserRepository (public.user_login)"]
        CR["FinancialCategoryRepository (tenant.category)"]
        UPR["UserProfileRepository (tenant.user_profile)"]
        IR["InvestmentRepository (tenant.investment)"]
        SR["SavingRepository (tenant.saving)"]
        LR["LiabilityRepository (tenant.liability)"]
        ER["ExpenseRepository (tenant.expense)"]
    end

    AC --> AS
    BC --> PS
    BC --> AtS
    BC --> LS
    IC --> IS
    CC --> CS
    UC --> UPS

    AS -.-> ASI
    PS -.-> PSI
    AtS -.-> AtSI
    LS -.-> LSI
    IS -.-> ISI
    CS -.-> CSI
    UPS -.-> UPSI

    ASI --> UR
    ASI --> TPS
    ASI --> UPR
    PSI --> AtS
    PSI --> LS
    AtSI --> IR
    AtSI --> SR
    LSI --> LR
    LSI --> CR
    ISI --> IR
    ISI --> CR
    CSI --> CR
    UPSI --> UPR

    TC --> TIR
    TIR --> MCP
```

---

## 2. Multi-Tenancy Core Subsystem

The multi-tenancy subsystem manages schema isolation transparently at the database connection layer without contaminating business logic with user IDs.

### 2.1 [`TenantContext.java`](../server/src/main/java/com/greenboard/investman/multitenancy/TenantContext.java)
ThreadLocal storage holding the active tenant schema for the duration of the HTTP request thread.
```java
public final class TenantContext {
    public static final String DEFAULT_TENANT = "public";
    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();

    public static void setTenantId(String tenantId) { CURRENT_TENANT.set(tenantId); }
    public static String getTenantId() {
        String tenant = CURRENT_TENANT.get();
        return tenant != null && !tenant.isBlank() ? tenant : DEFAULT_TENANT;
    }
    public static void clear() { CURRENT_TENANT.remove(); }
}
```

### 2.2 [`TenantIdentifierResolver.java`](../server/src/main/java/com/greenboard/investman/multitenancy/TenantIdentifierResolver.java)
Implements `CurrentTenantIdentifierResolver<String>` and `HibernatePropertiesCustomizer`. Feeds the current tenant schema name directly to Hibernate 6's multi-tenancy contract.

### 2.3 [`SchemaMultiTenantConnectionProvider.java`](../server/src/main/java/com/greenboard/investman/multitenancy/SchemaMultiTenantConnectionProvider.java)
Extends `AbstractDataSourceBasedMultiTenantConnectionProviderImpl<String>`. On connection checkout, sets the PostgreSQL search path:
```sql
SET search_path TO "<tenant_schema>", public;
```
On release, safely restores the connection back to `public;`.

### 2.4 [`TenantProvisioningService.java`](../server/src/main/java/com/greenboard/investman/multitenancy/TenantProvisioningService.java)
Handles dynamic tenant schema lifecycle and profile persistence:
* **`provisionTenant(String schemaName)`**: Executes `CREATE SCHEMA IF NOT EXISTS "<schema>"` and programmatic Flyway migrations from `classpath:db/migration/tenants` to establish isolated tenant tables.
* **`initTenantProfile(schemaName, firstName, ...)`**: Seeds the default user profile directly inside the newly provisioned tenant schema via dedicated JDBC connection, avoiding Hibernate cross-tenant session binding issues during registration.
* **`getTenantProfile(schemaName)`**: Reads the tenant profile for authentication responses without requiring premature `TenantContext` switching.

---

## 3. Dependency Inversion & Clean Code Principles

To strictly adhere to SOLID and Clean Code principles:
1. **Zero Field Injection**: Field injection (`@Autowired`) is strictly prohibited. Every component uses explicit constructor injection.
2. **Compactness Over Verbosity**:
   - Complex conditional ladders (e.g. error code handlers, domain categorization) use constant dictionary maps ($O(1)$ lookup) rather than repetitive `switch-case` or `if-else` cascades.
3. **Zero UI Formatting in Backend**:
   - All monetary values are plain JSON numbers backed by `BigDecimal` (`NUMERIC` columns).
   - All entity identifiers are pure UUID strings.
   - Formatting (currency signs, percentages, icons, colors) is exclusively executed by the client UI.

### Example: [`InvestmentServiceImpl.java`](../server/src/main/java/com/greenboard/investman/service/investment/impl/InvestmentServiceImpl.java)
```java
@Service
public class InvestmentServiceImpl implements InvestmentService {

    public InvestmentServiceImpl(InvestmentRepository investmentRepository,
                                 FinancialCategoryRepository categoryRepository,
                                 CashTransactionService cashTransactionService) { /* assign fields */ }

    @Override
    @Transactional
    public HoldingVO markAsSold(String id, MarkSoldRequestVO request) {
        Investment investment = investmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found: " + id));
        if (investment.isSold()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Investment is already sold");
        }
        // set sold, sellingPrice and soldDate; then, only for a gain:
        // cashTransactionService.createTransaction(<Capital Gains income entry>)
        // A failure there rolls the sale back, since the method is @Transactional.
        return toHolding(investmentRepository.save(investment));
    }

    private static HoldingVO toHolding(Investment inv) {
        BigDecimal currentValue = inv.isSold() ? null : inv.currentValue();
        BigDecimal gain = (inv.isSold() ? inv.getSellingPrice() : currentValue).subtract(inv.getBuyingPrice());
        // ... new HoldingVO(..., currentValue, gain, percent(gain, inv.getBuyingPrice()), ...)
    }
}
```

---

## 4. Detailed Component Catalog

### 4.1 Controllers

| Controller | Base Path | Key Responsibilities |
| :--- | :--- | :--- |
| [`AuthController`](../server/src/main/java/com/greenboard/investman/controller/auth/AuthController.java) | `/api/v1/auth` | Registration (`/register`), sign-in (`/login`, sets the HttpOnly `mio_session` cookie), sign-out (`/logout`, clears it) and password reset. |
| [`BalanceController`](../server/src/main/java/com/greenboard/investman/controller/balance/BalanceController.java) | `/api/v1/balance` | Balance resources: `GET /summary` (totals, net worth, equity ratio, assets by category), `GET /assets`, and `GET/POST/PUT/DELETE /liabilities`. |
| [`InvestmentController`](../server/src/main/java/com/greenboard/investman/controller/investment/InvestmentController.java) | `/api/v1/investments` | Full CRUD operations (`GET`, `POST`, `PUT`, `DELETE`) for tenant investment assets. |
| [`CategoryController`](../server/src/main/java/com/greenboard/investman/controller/category/CategoryController.java) | `/api/v1/categories` | Retrieves the user's categories (built-in and their own) by domain. |
| [`UserController`](../server/src/main/java/com/greenboard/investman/controller/user/UserController.java) | `/api/v1/users` | The signed-in user's profile (read and correct), the download of all their data, and deleting the account. |
| [`SpaController`](../server/src/main/java/com/greenboard/investman/controller/spa/SpaController.java) | Direct routes | Intercepts SPA route entries (`/overview`, `/investments`, `/login`, etc.) and forwards to `/index.html`. |

### 4.2 Services & Implementations

| Interface | Implementation | Operations & Business Rules |
| :--- | :--- | :--- |
| [`AuthService`](../server/src/main/java/com/greenboard/investman/service/auth/AuthService.java) | `AuthServiceImpl` | Registers master login, provisions private tenant schema, runs Flyway migrations, and mints JWTs with tenant claims. |
| [`PortfolioService`](../server/src/main/java/com/greenboard/investman/service/balance/PortfolioService.java) | `PortfolioServiceImpl` | Computes aggregate net worth = $\sum \text{Assets} - \sum \text{Liabilities}$, and calculates equity ratio percentage. |
| [`AssetService`](../server/src/main/java/com/greenboard/investman/service/balance/AssetService.java) | `AssetServiceImpl` | Aggregates investment and saving assets from the tenant schema. |
| [`LiabilityService`](../server/src/main/java/com/greenboard/investman/service/balance/LiabilityService.java) | `LiabilityServiceImpl` | Manages tenant debt obligations and loan records. |
| [`InvestmentService`](../server/src/main/java/com/greenboard/investman/service/investment/InvestmentService.java) | `InvestmentServiceImpl` | Full CRUD operations for portfolio holdings in the tenant schema. |
| [`UserProfileService`](../server/src/main/java/com/greenboard/investman/service/user/UserProfileService.java) | `UserProfileServiceImpl` | Reads and corrects the profile in the tenant schema; a new e-mail is also written to `user_login` and must be unused (409). |
| [`AccountDataService`](../server/src/main/java/com/greenboard/investman/service/user/AccountDataService.java) | (concrete) | `export`: one `AccountExportVO` built from the other services' own VOs. `delete`: checks the password (wrong ones count toward the sign-in limit), deletes `user_login`, then `TenantProvisioningService.dropTenant`. |

### 4.3 Spring Data JPA Repositories

| Repository | Entity | Key Query Methods |
| :--- | :--- | :--- |
| [`UserRepository`](../server/src/main/java/com/greenboard/investman/repository/user/UserRepository.java) | `User` (Shared) | `findByUsername(String username)`, `existsByUsername(String username)` |
| [`FinancialCategoryRepository`](../server/src/main/java/com/greenboard/investman/repository/category/FinancialCategoryRepository.java) | `FinancialCategory` (Tenant) | `findByDomain(FinancialDomain domain)` |
| [`UserProfileRepository`](../server/src/main/java/com/greenboard/investman/repository/user/UserProfileRepository.java) | `UserProfile` (Tenant) | `findTopByOrderByIdAsc()` |
| [`InvestmentRepository`](../server/src/main/java/com/greenboard/investman/repository/investment/InvestmentRepository.java) | `Investment` (Tenant) | `findAll()`, `findById(String id)`, `save(Investment inv)`, `deleteById(String id)` |
| [`SavingRepository`](../server/src/main/java/com/greenboard/investman/repository/saving/SavingRepository.java) | `Saving` (Tenant) | `findAll()`, `findById(String id)` |
| [`LiabilityRepository`](../server/src/main/java/com/greenboard/investman/repository/liability/LiabilityRepository.java) | `Liability` (Tenant) | `findAll()`, `save(Liability l)`, `deleteById(String id)` |

### 4.4 Sign-in Session

- **Server**: the JWT travels only in the `mio_session` cookie (`HttpOnly`, `Secure` outside the `local` profile, `SameSite=Strict`, `Path=/api`). [`JwtAuthenticationFilter`](../server/src/main/java/com/greenboard/investman/security/JwtAuthenticationFilter.java) reads only that cookie, and not on `/api/v1/auth/**`. CSRF is on (`csrf.spa()`): changes need `X-XSRF-TOKEN` equal to the `XSRF-TOKEN` cookie, which every response sets.
- **UI**: [`AuthService`](../imui/src/app/services/auth.service.ts) keeps `currentUser` in memory; `restoreSession()` (an app initializer) asks `GET /api/v1/users/profile` who is signed in (204 when nobody is), and `logout()` calls `POST /api/v1/auth/logout`. Angular's `HttpClient` sends the XSRF header by itself. Calling the API with curl needs a cookie jar; see the [API reference](api-reference.md#1-authentication-endpoints).

### 4.5 UI Routes & Static Files

- **Lazy pages**: every route in [`app.routes.ts`](../imui/src/app/app.routes.ts) uses `loadComponent`, so the first download holds the app shell and the page being opened; other pages download when first opened.
- **Stale page files**: `reloadOnStalePage` in [`app.config.ts`](../imui/src/app/app.config.ts) handles a tab left open across a release. When opening a page fails because its file is gone, it loads that URL afresh once (a `sessionStorage` flag, cleared after the next successful navigation, stops a reload loop); other navigation errors are left alone.
- **Caching**: [`StaticResourceConfiguration`](../server/src/main/java/com/greenboard/investman/config/StaticResourceConfiguration.java) serves `/*.js`, `/*.css` and `/media/**` with `Cache-Control: max-age=31536000, public, immutable`. Their names carry a content hash (`"outputHashing": "all"`), so only hashed files may be put under `/media/`. `index.html` and `/api/**` keep `no-store`.

### 4.6 Accessibility Checklist for New Screens

Every new page, form or dialog meets these before it merges:

- **Title**: the route has `title: '<Page> · Mio Wealth'` in [`app.routes.ts`](../imui/src/app/app.routes.ts), distinct from every other page.
- **Labels**: each field has a `<label for>` matching its `id`, the right `type`, `autocomplete` where one applies (`username`, `current-password`, `new-password`, `email`, `given-name`, `family-name`, `tel`), and `inputmode="decimal"` on amounts. Its error text has an id that the field names in `aria-describedby`.
- **Names**: a button or link that shows only an icon has an `aria-label` saying what it does; a row action in `app-data-table` gets the row's name from `rowLabelKey` (default `name`). Icon SVGs carry `aria-hidden="true"`. Links say where they go.
- **Dialogs**: use [`app-modal-dialog`](../imui/src/app/shared/components/modal-dialog/modal-dialog.component.ts) (or `app-confirm-dialog`, which wraps it) with a `title`. It names itself from that title, focuses the first field, keeps Tab inside, closes on Escape and gives focus back to the opener.
- **Messages**: show results with `ToastService`. The toast region is announced politely, and `danger` toasts as alerts, without moving focus.
- **Scan**: add the page to `PAGES` in [`imui/e2e/fixtures.ts`](../imui/e2e/fixtures.ts) so the smoke tests scan it.

### 4.7 End-to-End Smoke Tests

[`imui/e2e/`](../imui/e2e) holds Playwright tests that run in Chromium against the started app and its real database (CI job `e2e`; locally `npm run e2e`, see the README):

- **Main journey** (`journey.spec.ts`): signs up and signs in through the pages, adds an investment (₹10,000), a saving (₹5,000), a debt (₹2,000) and an income entry, checks the overview's assets, split, debts, net worth and recent activity, and signs out.
- **Every page** (`pages.spec.ts`, one shared signed-in user): each page in `PAGES` survives a reload of its URL, fits 360×740 and 390×844 with no sideways scrolling, and has no axe violation of serious or critical impact; the phone menu opens and closes; login and sign-up fit a phone and pass the scan signed out.
- Selectors use roles and labels only, so a missing label fails a test. Each test waits on what it expects to see, never a fixed sleep; CI retries a failed test once and keeps the HTML report and the server log for 14 days.

---

## 5. Global Exception Handling & Error Envelope

Every error leaves [`GlobalExceptionHandler`](../server/src/main/java/com/greenboard/investman/exception/GlobalExceptionHandler.java) (`@RestControllerAdvice`) through one `build(status, message, request)` helper, so all answers share the same `ErrorResponseVO` body. Client errors (4xx) are logged as a warning; unexpected errors are logged with their stack trace and never leak details to the client.

| Cause | Status | `message` |
|---|---|---|
| Bean Validation on a request body (`MethodArgumentNotValidException`) | 400 | `"<field>: <problem>"`, sorted and joined with `, `, e.g. `"amount: must be more than 0"` |
| Bean Validation on a path or query value (`ConstraintViolationException`) | 400 | `"<field>: <problem>"` |
| Body is not JSON (`HttpMessageNotReadableException`) | 400 | `"Request body is not valid JSON"` |
| Body has a wrong type or unknown enum value | 400 | `"Request has an invalid value for <field>"` |
| Query or path value of the wrong type, e.g. `?type=GIFT` (`MethodArgumentTypeMismatchException`) | 400 | `"Request has an invalid value for <name>"` |
| Business rule in a service (`IllegalArgumentException`, `ResponseStatusException(BAD_REQUEST)`) | 400 | the rule, e.g. `"categoryCode is not a valid saving category"` |
| Wrong user ID or password (`BadCredentialsException`) | 401 | the reason |
| Missing or expired token | 401 | from the security entry point |
| Unknown record (`ResponseStatusException(NOT_FOUND)`) | 404 | e.g. `"Investment not found: <id>"` |
| Unknown endpoint (`NoResourceFoundException`) | 404 | `"No endpoint <METHOD> <path>"` |
| Conflict, e.g. selling twice or a duplicate category code | 409 | the reason |
| Any other Spring 4xx (e.g. 405, 415) | its status | Spring's detail |
| Anything else | 500 | always `"Something went wrong. Please try again."` |

Field problems come from `ValidationMessages.properties`, which words each constraint once without the field name ("is required", "must be at most 150 characters"); the handler puts the field in front.

### Standard Error Response Format:
```json
{
  "timestamp": "2026-09-20T20:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "amount: must be more than 0, title: is required",
  "path": "/api/v1/cash-flow/transactions",
  "requestId": "6f1c2d0e-8a4b-4f7e-9c1a-3b5d7e9f0a12"
}
```
`requestId` is the request's ID from `RequestIdFilter`, the same as the `X-Request-Id` response header and the ID on that request's log lines. The 401 bodies written by `JwtAuthenticationFilter` and the security entry point carry it too.

The client-side Angular [`errorInterceptor`](../imui/src/app/interceptors/error.interceptor.ts) shows the server's `message` as a toast. When there is none it uses a plain fallback for "can't reach the server", 403, 404 and 5xx. For a 5xx it adds "Reference: <requestId>", so a user can quote it.
