# Mio Wealth (Investman) — Master Architecture & Documentation

[![CI](https://github.com/firojm57/mio-wealth/actions/workflows/ci.yml/badge.svg)](https://github.com/firojm57/mio-wealth/actions/workflows/ci.yml)

Every pull request and push to `main` runs four checks: server tests against a throwaway Postgres, UI tests plus a production build, end-to-end smoke tests in Chromium against the started app, and a Docker image build that is never pushed anywhere.

Welcome to **Mio Wealth** (Investman), a cloud-native, enterprise-grade personal finance, wealth portfolio, and investment management platform built with modern **Angular 21** and **Spring Boot 4.2 (Java 21)**.

---

## 💎 Production-Grade Architectural Highlights

Mio Wealth follows strict **Clean Code Architecture**, high-cohesion/low-coupling domain design, and cloud-native scalability:

- **Enterprise Schema-per-Tenant Multi-Tenancy**: Isolated PostgreSQL schemas per tenant (`tenant_<uuid>`) dynamically routed via `search_path` over a shared HikariCP pool. Global authentication and category catalog reside in the shared `public` schema.
- **Investment Full CRUD Operations**: End-to-end holdings lifecycle management (`GET`, `POST`, `PUT`, `DELETE`) with accessible custom modals, dynamic category selection from database, and reactive Angular signals.
- **UUID v4 Auto-Generated Primary Keys**: Every transactional entity (`user_login`, `user_profile`, `investment`, `saving`, `liability`, `cash_transaction`) uses standard `VARCHAR(36)` UUID v4 keys.
- **Natural Primary Key Category Catalog**: A normalized `financial_category` table with `code VARCHAR(50) PRIMARY KEY` partitioned into 4 macro domains (`INVESTMENT`, `SAVING`, `EXPENSE`, `LIABILITY`), avoiding artificial numeric surrogate keys.
- **Independent REST Resource Endpoints**: Decomposed legacy monolithic responses into decoupled, single-responsibility micro-APIs (`/balance/summary`, `/balance/assets`, `/balance/liabilities`, `/categories`, `/investments`).
- **Zero UI Leakage & Pure Numeric API**: Java DTOs/VOs transmit raw numeric values (`double`, `long`, `int`). Presentation formatting (currency symbols like `₹`, icon resolution, percentages) is handled strictly in the Angular presentation layer.
- **Efficient UI State & Domain Icons**: $O(1)$ macro domain icon lookup (`getDomainIcon(domain)`) and compact dictionary error handling.
- **Responsive 3-Column Dashboard**: Symmetrical, balanced overview layout without clutter or bloated widgets.

---

## 🧭 System Documentation Index

The complete architectural specifications, database schema, security filters, and REST APIs are documented in the [`/docs`](docs/) directory:

| Document | Scope | Description |
| :--- | :--- | :--- |
| [**1. High-Level Architecture**](docs/high-level-architecture.md) | High-Level | System topology, enterprise Schema-per-Tenant multi-tenancy, monorepo unified Fat JAR packaging, Docker container orchestration, and SPA routing. |
| [**2. Low-Level Design**](docs/low-level-design.md) | Low-Level | Class hierarchies, multi-tenancy connection provider & identifier resolver, Spring Data JPA repositories, DTO/VO mapping layers, and global exception handling. |
| [**3. Database Schema**](docs/database-schema.md) | Low-Level | Schema-per-Tenant ER diagram, master `public` vs isolated `tenant_<uuid>` tables, column types, constraints, and Flyway migration architecture. |
| [**4. Security & Authentication**](docs/security-architecture.md) | Low & High | Spring Security 7 stateless filter chain, JWT lifecycle with embedded tenant claims, BCrypt hashing, CORS, and session management. |
| [**5. REST API Reference**](docs/api-reference.md) | Specification | Complete API catalog for independent endpoints (`/categories`, `/balance/summary`, `/balance/assets`, `/balance/liabilities`, `/investments` full CRUD), payloads, validation rules, and status codes. |
| [**6. Sequence Diagrams**](docs/sequence-diagrams.md) | Workflows | Step-by-step Mermaid sequence flows for registration & tenant provisioning, login, dynamic schema connection routing, investment CRUD, and session expiration. |
| [**7. API URL Design & Swagger Guide**](docs/api-design-and-swagger.md) | Standards & Tooling | REST URL conventions, View vs Data routing architecture, and how to generate interactive Swagger UI & OpenAPI 3 specs. |
| [**8. Production Deployment**](docs/deployment.md) | Operations | Choosing a server in India, server set-up, HTTPS with Caddy, backups and restore, releases and rollback. |

---

## 🏗️ Technology Stack & Versions

```mermaid
graph TD
    subgraph Frontend["Client Tier (Angular 21)"]
        UI_A["Angular 21.2 (Standalone Components)"]
        UI_B["Tailwind CSS 4.3 (Modern Design Tokens)"]
        UI_C["RxJS 7.8 (Reactive Data Streams)"]
        UI_D["Ngx-Translate 17 (i18n Localization)"]
        UI_E["Vitest 4.1 (Unit Testing Engine)"]
    end

    subgraph Backend["Application Tier (Spring Boot 4.2)"]
        BE_A["Java 21 LTS (Amazon Corretto / Temurin)"]
        BE_B["Spring Boot 4.2.0 (Cloud-Native Framework)"]
        BE_C["Spring Security 7 (Stateless JWT Auth)"]
        BE_D["Spring Data JPA / Hibernate 7.4 (ORM)"]
        BE_E["HikariCP 7.1 (Connection Pooling)"]
        BE_F["Flyway 12 (Database Migrations)"]
    end

    subgraph Persistence["Data & Infrastructure Tier"]
        DB_A["PostgreSQL 16 Alpine (Primary Database)"]
        INF_A["Docker Engine & Docker Compose v2"]
        INF_B["Multi-Stage Production Container (Alpine JRE 21)"]
    end

    Frontend -->|HTTP / JSON :8080| Backend
    Backend -->|JDBC / Connection Pool :5432| Persistence
```

The server stays on a Spring Boot line that still gets free security fixes: upgrade to the next line before the current one's open-source support ends (see the dates on spring.io/projects/spring-boot#support).

---

## 📐 Spec-Driven Changes (OpenSpec)

Changes are planned with [OpenSpec](https://github.com/Fission-AI/OpenSpec): specs live in [`openspec/specs`](openspec/specs/), proposals in [`openspec/changes`](openspec/changes/), and project rules in [`openspec/config.yaml`](openspec/config.yaml). In Claude Code, start with `/openspec-propose "your idea"`, then apply and archive the change.

## ⚖️ Privacy Notice and Terms

The texts users agree to at sign-up live in [`imui/src/app/components/legal/`](imui/src/app/components/legal/) (`/privacy` and `/terms`). When either changes, set the new date in both `LEGAL_VERSION` (`legal.ts`) and `app.legal.version` (`server/src/main/resources/application.yml`); a test fails if they differ. What data is kept and where is in [`docs/security-architecture.md`](docs/security-architecture.md#7-personal-data-and-consent).

---

## ⚡ Deployment & Running Modes

### 1. Production Mode (Docker Compose — Zero Host Dependencies)
The production standard encapsulates both the compiled Angular SPA and the Spring Boot backend into a single immutable, non-root Docker container:
Two values are required and have no default. Put them in `.env` (copy `.env.example`):
* `JWT_SECRET`: at least 32 bytes, e.g. `openssl rand -base64 48`. Changing it signs every user out once.
* `POSTGRES_PASSWORD`: a strong database password.

```bash
cp .env.example .env   # then fill JWT_SECRET and POSTGRES_PASSWORD
# Start PostgreSQL and unified Spring Boot app
docker compose up -d --build
```
`docker compose` refuses to start while either value is missing.
* **Application URL**: `http://localhost:8080`
* **PostgreSQL Port**: `localhost:5432` (both ports are published on `127.0.0.1` only)

For a real server (HTTPS through Caddy, nothing else reachable from outside, daily off-host backups, releases and rollback), follow the [production deployment guide](docs/deployment.md).

### 2. Standalone Fat JAR Execution
```bash
# Compile Angular static files into Spring Boot static resources (works on Windows, macOS and Linux)
cd imui && npm ci && npm run build:static

# Package and run executable JAR
cd ../server
./mvnw clean package -DskipTests
JWT_SECRET=... SPRING_DATASOURCE_PASSWORD=... java -jar target/investman-0.0.1-SNAPSHOT.jar
```

### 3. Local Development Mode (Decoupled Hot Reload)
* **Backend API**: Run Spring Boot server on port `8080` with the `local` profile (`./mvnw spring-boot:run -Dspring-boot.run.profiles=local` from `server/`). The profile supplies the local database login (`postgres`/`root`) and a development-only JWT secret, so no environment variables are needed. Never use it in production.
* **After a `V1` migration changes**: before the first release, schema changes edit the `V1` scripts directly (see [database schema](docs/database-schema.md)), so recreate your local database when you pull one (`docker compose down -v`, or drop and recreate `investmanDB`).
* **Frontend Dev Server**: Run Angular live-reload server on port `4200` (`npm start` from `imui/`). Requests to `/api/**` are seamlessly proxied to `http://localhost:8080` with zero CORS hurdles.

### 4. One-Command Build & Run (`run.sh` / `run.bat`)
From the project root, with PostgreSQL running on port `5432` (for example `docker compose up -d postgres`):
```bash
./run.sh      # Linux / macOS
run.bat       # Windows
```
Both scripts install UI packages on first run, compile the Angular UI, embed it into `server/src/main/resources/static/`, and start the Spring Boot server with the `local` profile on `http://localhost:8080`.

### 5. End-to-End Smoke Tests (Playwright)
With the app running on `http://localhost:8080` (for example from `run.sh`), from `imui/`:
```bash
npx playwright install chromium   # first time only
npm run e2e                       # E2E_BASE_URL=http://localhost:4200 npm run e2e to test the dev server instead
```
The suite signs up two new users, so a third run within 15 minutes meets the sign-up limit (5 per address); restart the server to clear it. Test users stay in your local database; drop and recreate `investmanDB` to clear them. On a failure, `npx playwright show-report` opens the report with a trace of each failed test.

---

## License

Copyright (c) 2026 Firoj Mujawar. All Rights Reserved.

This repository and its source code are **strictly proprietary and confidential**. Unauthorized copying, modification, distribution, or use of this software, via any medium, is strictly prohibited without prior written permission. See [LICENSE](LICENSE) for details.
