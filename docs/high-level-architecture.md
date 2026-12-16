# High-Level Architecture & System Design

This document describes the high-level system architecture, deployment topology, enterprise Schema-per-Tenant multi-tenancy, monorepo unified packaging, container virtualization, and database portability strategy for **Mio Wealth**.

---

## 1. System Architecture Overview

Mio Wealth is engineered according to the **12-Factor App** methodology and cloud-native architectural patterns. The system serves as a unified wealth and financial management platform where a client-side Single Page Application (SPA) communicates statelessly with a Java REST backend over HTTPS/HTTP, leveraging enterprise-grade schema isolation for strict tenant data segregation.

```mermaid
graph TB
    subgraph ClientBrowser["Client Tier (Web Browser / Mobile Viewport)"]
        SPA["Angular 21 Single Page Application<br/>(Signals, RxJS, Reactive Modals, i18n)"]
        Storage["Browser Session Storage<br/>(JWT Token with Tenant Claim)"]
        SPA <--> Storage
    end

    subgraph AppContainer["Docker Container: mio-wealth-app (:8080)"]
        subgraph WebServer["Embedded Apache Tomcat 10.1"]
            StaticFilter["Static Resource Handler<br/>(/index.html, *.js, *.css, /assets)"]
            SpaController["SpaController<br/>(Client-Side Route Forwarding)"]
            SecFilter["Spring Security 6 Filter Chain<br/>(JwtAuthenticationFilter & TenantContext)"]
            Dispatcher["Spring MVC DispatcherServlet"]
        end

        subgraph BusinessLayer["Application Services Tier"]
            AuthSvc["AuthService<br/>(BCrypt, Tenant Provisioning)"]
            PortfolioSvc["PortfolioService<br/>(Net Worth & Summary Metrics)"]
            AssetSvc["AssetService<br/>(Investments & Savings Assets)"]
            LiabSvc["LiabilityService<br/>(Debt CRUD)"]
            InvestSvc["InvestmentService<br/>(Full Investment CRUD)"]
            CatSvc["CategoryService<br/>(Global Catalog)"]
            UserSvc["UserService & UserProfileService"]
        end

        subgraph MultiTenancyCore["Multi-Tenancy Routing & Connection Layer"]
            TenantCtx["TenantContext<br/>(ThreadLocal Tenant ID)"]
            TenantConn["SchemaMultiTenantConnectionProvider<br/>(PostgreSQL search_path Router)"]
            TenantRes["TenantIdentifierResolver<br/>(Current Tenant Identifier)"]
            TenantProv["TenantProvisioningService<br/>(Flyway Tenant Migration Runner)"]
            HikariPool["HikariCP Connection Pool<br/>(Shared High-Performance Pool)"]
        end

        subgraph PersistenceLayer["Data Access Tier (JPA & Hibernate 6)"]
            UserRepo["UserRepository"]
            CatRepo["FinancialCategoryRepository"]
            ProfileRepo["UserProfileRepository"]
            InvestRepo["InvestmentRepository"]
            SavingRepo["SavingRepository"]
            LiabRepo["LiabilityRepository"]
            ExpRepo["ExpenseRepository"]
        end
    end

    subgraph DataTier["Database Container: mio-wealth-postgres (:5432)"]
        subgraph SharedMaster["Master Schema: public"]
            UserLoginTbl[("public.user_login<br/>(Auth & Tenant Mapping)")]
            CatTbl[("public.financial_category<br/>(Global Canonical Catalog)")]
        end

        subgraph TenantA["Tenant Schema: tenant_uuid_a"]
            InvestA[("investment")]
            SavingA[("saving")]
            LiabA[("liability")]
            ExpA[("expense")]
            ProfA[("user_profile & user_address")]
        end

        subgraph TenantB["Tenant Schema: tenant_uuid_b"]
            InvestB[("investment")]
            SavingB[("saving")]
            LiabB[("liability")]
            ExpB[("expense")]
            ProfB[("user_profile & user_address")]
        end
    end

    SPA -->|1. Static Assets GET /| StaticFilter
    SPA -->|2. SPA Route GET /investments| SpaController
    SPA -->|3. REST API Calls /api/v1/*| SecFilter
    SpaController -->|Forward| StaticFilter
    SecFilter -->|Populate TenantContext| TenantCtx
    SecFilter -->|Authenticated Context| Dispatcher
    Dispatcher --> AuthSvc
    Dispatcher --> PortfolioSvc
    Dispatcher --> AssetSvc
    Dispatcher --> LiabSvc
    Dispatcher --> InvestSvc
    Dispatcher --> CatSvc
    Dispatcher --> UserSvc
    AuthSvc --> TenantProv
    TenantCtx --> TenantRes
    TenantRes --> TenantConn
    TenantConn --> HikariPool
    HikariPool -->|SET search_path TO tenant_id, public| SharedMaster
    HikariPool --> TenantA
    HikariPool --> TenantB
```

---

## 2. Enterprise Schema-per-Tenant Multi-Tenancy

Mio Wealth implements **Schema-per-Tenant Multi-Tenancy** in PostgreSQL and Spring Boot 3.4 (Hibernate 6.6). This architecture guarantees complete physical logical data isolation between users while maintaining operational simplicity and high hardware utilization.

### Multi-Tenancy Architecture Principles:
1. **Shared Master Schema (`public`)**:
   - Contains global system entities that span across all tenants:
     - `public.user_login`: Master identity table containing credentials (BCrypt password hash), user status, role, and the assigned `tenant_schema` identifier.
     - `public.financial_category`: Canonical master catalog of investment, saving, liability, and expense categories accessible across all tenants.
2. **Isolated Per-Tenant Schemas (`tenant_<uuid>`)**:
   - Each registered user owns a private PostgreSQL schema named using a cryptographically random UUID v4 string (sanitized with alphanumeric underscores, e.g., `tenant_a1b2c3d4e5f64a1b8c2d3e4f5a6b7c8d`).
   - Tenant tables include: `user_profile`, `user_address`, `investment`, `saving`, `liability`, `expense`.
   - **Zero User ID Foreign Keys**: Because all records reside in a strictly dedicated schema, tables do not store `user_id` foreign keys. This eliminates cross-tenant data leakage vulnerabilities at the database engine level.
3. **Dynamic Connection Routing via PostgreSQL `search_path`**:
   - The application maintains a single, high-performance HikariCP connection pool.
   - When a connection is checked out for a request, [`SchemaMultiTenantConnectionProvider`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/multitenancy/SchemaMultiTenantConnectionProvider.java) dynamically executes:
     ```sql
     SET search_path TO "tenant_1234567890", public;
     ```
   - On connection release, `search_path` is safely reverted to `public;`.
   - Resolving against `"tenant_...", public` allows queries in tenant tables to seamlessly reference `public.financial_category` without cross-schema qualification overhead.
4. **Automated Tenant Lifecycle & Provisioning**:
   - **User Registration**: [`TenantProvisioningService`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/multitenancy/TenantProvisioningService.java) executes `CREATE SCHEMA IF NOT EXISTS "<schema>"` and programmatically runs Flyway migrations from `classpath:db/migration/tenants` on the new schema.
   - **Start-up order**: Spring runs the shared migrations while it creates its beans. Then `TenantMigrationStartupRunner` (a `SmartInitializingSingleton`) migrates every registered tenant schema, before the web server opens its port, so no request ever reaches a half-migrated schema. If any schema fails, it tries the rest, then stops start-up with one error naming every failed schema (`Tenant migration failed for N schema(s): ...`); the process exits non-zero and the failed schema stays at its previous version. One broken schema stops the whole app on purpose: serving wrong numbers is worse than a short outage.
   - **Session Expiry & Re-Authentication**: The tenant schema assignment is permanent in `public.user_login`. When a user logs in after token expiration, the server issues a new JWT containing the existing tenant claim, connecting them immediately to their persistent schema.

---

## 3. Monorepo Unified Fat JAR Packaging

The application utilizes a **Unified Deployment Artifact** approach. Both the Angular frontend (`imui`) and the Spring Boot backend (`server`) reside in the same monorepo and compile into a single executable JAR (`investman-0.0.1-SNAPSHOT.jar`).

### Benefits of the Unified Model:
1. **Zero CORS Overheads**: The Angular SPA and REST API share the identical origin (`http://host:8080`). Browsers execute direct requests without triggering cross-origin preflight `OPTIONS` traffic.
2. **Atomic Versioning**: UI and API are deployed simultaneously. There is zero risk of frontend-backend version mismatch or breaking contract drift.
3. **Operational Simplicity**: Deployment targets (Docker, AWS ECS, GCP Cloud Run, Kubernetes) manage a single container image.

```mermaid
graph LR
    subgraph BuildStage1["Stage 1: Frontend Build (Node.js 22)"]
        A1["imui/src & dependencies"] -->|npm run build| A2["Compiled Static Assets<br/>(dist/imui/browser/)"]
    end

    subgraph BuildStage2["Stage 2: Backend Build (Maven & JDK 21)"]
        B1["server/src & pom.xml"]
        A2 -->|Copied into| B2["src/main/resources/static/"]
        B1 --> B3["Maven Package"]
        B2 --> B3
        B3 -->|Generates| B4["Executable Fat JAR<br/>(investman-0.0.1-SNAPSHOT.jar)"]
    end

    subgraph BuildStage3["Stage 3: Hardened Runtime (JRE 21)"]
        C1["Alpine Linux + Eclipse Temurin JRE 21"]
        B4 -->|COPY --from=backend-builder| C2["Non-root user 'appuser'<br/>/app/app.jar"]
    end

    BuildStage1 --> BuildStage2 --> BuildStage3
```

---

## 4. Docker Infrastructure & Networking

The system is defined as an infrastructure-as-code deployment via `docker-compose.yml` operating on an isolated bridge network `mio-wealth-net`.

```mermaid
graph TB
    subgraph HostSystem["Host Operating System (Windows / Linux / WSL2)"]
        UserBrowser["Client Web Browser<br/>http://localhost:8080"]
        DBTool["Database Tool (DBeaver / psql)<br/>localhost:5432"]

        subgraph BridgeNetwork["Docker Network: mio-wealth-net (bridge)"]
            subgraph AppNode["Container: mio-wealth-app"]
                App["app.jar<br/>Port: 8080<br/>User: appuser (non-root)"]
            end

            subgraph DBNode["Container: mio-wealth-postgres"]
                DB["PostgreSQL 16 Alpine<br/>Port: 5432<br/>Database: investmanDB"]
                HealthCheck["Healthcheck: pg_isready<br/>Interval: 5s, Retries: 5"]
            end
        end

        subgraph VolumeStorage["Host Persistent Storage"]
            PersistVol[("Named Volume: postgres_data<br/>/var/lib/postgresql/data")]
        end
    end

    UserBrowser -->|127.0.0.1:8080| App
    DBTool -->|127.0.0.1:5432| DB
    App -->|Depends on DB healthy<br/>jdbc:postgresql://postgres:5432/investmanDB| DB
    DB --- PersistVol
```

### Key Infrastructure Specifications:
* **Container Hardening**: The application runs under a dedicated, unprivileged POSIX user (`appuser`, group `appgroup`).
* **Service Dependency Healthcheck**: The application container (`mio-wealth-app`) uses `depends_on: postgres: condition: service_healthy` ensuring Spring Boot only attempts database initialization after PostgreSQL is verified ready via `pg_isready`.
* **Data Durability**: Relational state is stored in the external volume `postgres_data`, surviving container teardown, rebuilds, and upgrades.
* **App Healthcheck**: the image's `HEALTHCHECK` calls `/actuator/health/readiness` every 30 s (60 s start period), so `docker compose ps` shows the app as unhealthy when it cannot serve, for example when the database is gone.

### Production layout
`docker-compose.prod.yml` sits on top of `docker-compose.yml` (on the server, `COMPOSE_FILE` in `.env` names both):
* **Caddy** (`deploy/Caddyfile`) is the only service with published ports (80 and 443). It gets and renews the Let's Encrypt certificate for `DOMAIN`, redirects HTTP to HTTPS and replaces any `X-Forwarded-For` a client sends.
* **App and PostgreSQL publish no ports** (`ports: !reset []`); they are reachable only on `mio-wealth-net`. The development file publishes them on `127.0.0.1` only.
* **Forwarded headers:** the app runs with `server.forward-headers-strategy: framework`, so it sees HTTPS (and Spring Security sends HSTS) and the real client IP used by the sign-in limits. This is safe only because the app's port is reachable from Caddy alone.
* **Content-Security-Policy:** `SecurityConfiguration` sends `script-src 'self'` and `frame-ancestors 'none'` on every response; the production Angular build turns off critical-CSS inlining because its inline `onload` handler would be blocked.
* **Logs:** every container rotates its logs (`json-file`, 10 MB, 5 files).
* **Backups:** `deploy/backup.sh` (daily from cron and before each release) dumps the whole database, keeps 14 days on the server and copies each dump off the server with `rclone`; `deploy/restore.sh` puts one back. Steps are in the [deployment guide](deployment.md).

### Operations: health, request IDs and logs
* **Health:** Spring Boot Actuator exposes only `GET /actuator/health`, `/actuator/health/liveness` and `/actuator/health/readiness`, without a sign-in and with status only (`show-details: never`). Readiness includes the database, so it answers 503 DOWN when PostgreSQL is unreachable; liveness stays UP. Mail is left out of health so a mail outage cannot take the app out of service. Every other Actuator endpoint answers 404.
* **Request IDs:** `RequestIdFilter` runs first on every request. It keeps an incoming `X-Request-Id` that matches `^[A-Za-z0-9-]{8,64}$` or makes a UUID, puts it in the logging context (`requestId`), returns it in the `X-Request-Id` response header and in every error body. Both log patterns print it in square brackets, so `grep <id>` finds every line of one request.
* **What logs may hold:** at INFO and above, log lines name the action, record IDs, user IDs and tenant schema names only. They never hold amounts, asset, saving, debt, category or tag names, e-mail addresses, phone numbers or people's names. Password reset links are logged only in the `local` profile.

---

## 5. Detachable Multi-Database Architecture

Mio Wealth supports **database detachability**: the ability to swap the backing database engine (PostgreSQL, MySQL, MariaDB, or H2) without modifying source code.

```mermaid
graph TD
    JPA["Spring Data JPA Repositories & Entities"] --> Hibernate["Hibernate ORM 6.6 Dialect Engine"]

    subgraph EnvConfig["Runtime Environment Injection"]
        URL["SPRING_DATASOURCE_URL"]
        DRIVER["SPRING_DATASOURCE_DRIVER"]
        USER["SPRING_DATASOURCE_USERNAME"]
        PASS["SPRING_DATASOURCE_PASSWORD"]
    end

    EnvConfig --> Hibernate

    subgraph SupportedEngines["Detachable Supported Engines"]
        PG["PostgreSQL (Default & Multi-Tenant)<br/>Driver: org.postgresql.Driver<br/>URL: jdbc:postgresql://..."]
        MY["MySQL / MariaDB<br/>Driver: com.mysql.cj.jdbc.Driver<br/>URL: jdbc:mysql://..."]
        H2["In-Memory H2 (Testing)<br/>Driver: org.h2.Driver<br/>URL: jdbc:h2:mem:..."]
    end

    Hibernate --> PG
    Hibernate --> MY
    Hibernate --> H2
```

### Portability Guarantees in Code:
1. **Vendor-Agnostic ID Generation**: All JPA entities declare `@GeneratedValue(strategy = GenerationType.UUID)` or natural keys, ensuring compatibility across relational database engines.
2. **Modular Flyway Migrations**:
   - `classpath:db/migration/shared`: Master shared catalog and login schemas.
   - `classpath:db/migration/tenants`: Modular, tenant-scoped schema definitions executed dynamically upon new tenant provisioning.
3. **Driver-Agnostic External Configuration**: Datasource driver classes, JDBC URLs, and credentials in `application.yml` are 100% externalized via standard Spring environment variables with zero hardcoding.

---

## 6. Single Page Application (SPA) Forwarding Engine

Because Angular utilizes HTML5 PushState routing (clean URLs like `/overview`, `/investments`, `/balance` without hash fragments), direct navigation or browser page reloads must not result in HTTP 404 Not Found from the embedded server.

`SpaController` maps `"/"`, `"/{path:[^.]*}"` and `"/{path:^(?!api$)[^.]*}/**"` to `forward:/index.html`, so a new Angular route needs no server change. Paths with a dot (`main-x.js`, `robots.txt`) fall through to the static resource handler, and `/api/...` is excluded so an unknown API call answers 404 JSON, not HTML.

```mermaid
sequenceDiagram
    autonumber
    actor User as Client Browser
    participant Tomcat as Embedded Tomcat
    participant SpaCtrl as SpaController
    participant StaticHandler as ResourceHttpRequestHandler
    participant Angular as Angular Router (Client)

    User->>Tomcat: GET /investments (Page Refresh)
    Tomcat->>SpaCtrl: Matches pattern "/{path:[^.]*}" (any path outside /api without a file extension)
    SpaCtrl-->>Tomcat: Returns "forward:/index.html"
    Tomcat->>StaticHandler: Resolves /static/index.html
    StaticHandler-->>User: HTTP 200 OK (index.html + JS scripts)
    User->>Angular: Angular boots in browser
    Angular->>Angular: Inspects window.location.pathname ("/investments")
    Angular-->>User: Renders InvestmentComponent view
```

### Controller Implementation ([`SpaController.java`](../server/src/main/java/com/greenboard/investman/controller/spa/SpaController.java)):
```java
@Controller
public class SpaController {
    @GetMapping({"/", "/{path:[^.]*}", "/{path:^(?!api$)[^.]*}/**"})
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
```
All client-side route entries are intercepted and transparently dispatched to `/index.html` server-side, enabling full deep-linking and browser navigation resilience.
