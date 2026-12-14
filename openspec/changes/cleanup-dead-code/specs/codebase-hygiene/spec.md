# Spec Delta

## Purpose

Keeps the Mio Wealth repository free of the unused dependencies, code, database tables, endpoints and stale documentation found in the production-readiness audit, so the code that remains is the code that runs.

## ADDED Requirements

### Requirement: No unused server dependencies or classes
The server SHALL NOT depend on database drivers other than PostgreSQL, and SHALL NOT contain `ServletInitializer`, the `Expense` entity or its repository.

#### Scenario: Dependency tree
- **WHEN** `./mvnw dependency:tree` is run
- **THEN** it lists no MySQL or H2 artifact

### Requirement: No unused tables
Tenant schemas SHALL NOT contain an `expense` table, and the shared schema SHALL NOT contain a `financial_category` table.

#### Scenario: Existing user after release
- **WHEN** the release's migrations run on an existing user's schema
- **THEN** the `expense` table is gone and all other data is unchanged

### Requirement: One read endpoint per balance view
The balance API SHALL offer `GET /api/v1/balance` for totals, assets and liabilities together and `GET /api/v1/balance/liabilities` for the Debt page, and SHALL NOT offer `GET /api/v1/balance/summary` or `GET /api/v1/balance/assets`.

#### Scenario: Balance page
- **WHEN** a user opens the Balance page
- **THEN** the page makes one balance request and shows the same totals, assets and liabilities as before

### Requirement: No unused UI assets or scripts
The UI project SHALL NOT contain the `ref-images` folder, the GitHub Pages deploy scripts or the `gh-pages` dependency.

#### Scenario: Clean install
- **WHEN** `npm ci` runs in `imui`
- **THEN** `gh-pages` is not installed

### Requirement: Docs match the code
The API description and `docs/database-schema.md` SHALL state the proprietary licence, contain no links to local file paths, and describe only tables that exist.

#### Scenario: Link check
- **WHEN** someone searches the docs for `file:///`
- **THEN** nothing is found
