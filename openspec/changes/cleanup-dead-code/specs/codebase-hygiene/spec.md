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

#### Scenario: New user schema
- **WHEN** a user signs up and their schema is created
- **THEN** it has no `expense` table, and the shared schema has no `financial_category` table

### Requirement: No deprecated code remains
The code SHALL NOT contain endpoints, classes or methods marked deprecated, including the combined `GET /api/v1/balance` and `InvestmentVO`; the balance API SHALL offer `GET /api/v1/balance/summary`, `/assets` and `/liabilities`.

#### Scenario: Combined balance endpoint
- **WHEN** a client calls `GET /api/v1/balance`
- **THEN** the API answers 404 and the Balance page still shows the same totals, assets and liabilities from the three balance endpoints

#### Scenario: Nothing deprecated left
- **WHEN** a developer searches the server and UI code for deprecation markers
- **THEN** none is found

### Requirement: No tag leftovers
The server, UI, SQL scripts, translations and docs SHALL NOT refer to the removed tags feature.

#### Scenario: Tag search
- **WHEN** a developer searches the code, SQL, translations and docs for tag service, tag VO, tag fields, the tag input or tag translation keys
- **THEN** nothing is found, apart from Swagger's unrelated `@Tag` annotation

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
