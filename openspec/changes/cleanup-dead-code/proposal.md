# Proposal

## Why

The repository still carries pieces from the template it started from and from earlier designs that nothing uses: two database drivers for databases the app never talks to, a WAR start-up class for a JAR app, an `Expense` entity and table replaced by cash flow, a shared category table replaced by per-user categories, 3.4 MB of reference screenshots, a GitHub Pages deploy script for a UI that cannot work without its server, overlapping balance endpoints, code marked deprecated by the launch changes, and docs that describe the wrong licence, the wrong schema setting and links to a local Windows drive. Each one costs reading time, build time or a wrong assumption for whoever works on the code next, and some (the extra drivers) add security patches to track for nothing.

## What Changes

- **Server dependencies:** delete `mysql-connector-j` and `h2` from `pom.xml`.
- **Server code:** delete `ServletInitializer` (the app is packaged as a JAR), `model/expense/Expense` and `repository/expense/ExpenseRepository`, and the `@JsonDeserialize` annotations that repeat the deserializer `JacksonConfiguration` already registers for every `LocalDateTime`.
- **Database:** the unused `expense` table is removed from the tenant `V1` script and the unused `public.financial_category` table (with its seed rows) from the shared `V1` script. Neither is read or written by any code.
- **API:** delete everything the launch changes marked `@Deprecated`: `GET /api/v1/balance` with `PortfolioService.getFullBalance` and `BalanceSummaryVO` (deprecated by `show-real-dashboard-data`, which moved the overview to the lean `GET /api/v1/balance/summary`), and `InvestmentVO` (replaced by `HoldingVO` in `fix-investment-summary`). `GET /api/v1/balance/summary`, `/assets` and `/liabilities` stay as the balance resources.
- **UI:** delete the deprecated `BalanceService.loadBalanceSummary`, the `predeploy`/`deploy` scripts and the `gh-pages` dependency, and the `imui/ref-images` folder.
- **Docs:** the OpenAPI description states the proprietary licence instead of Apache 2.0; `docs/database-schema.md` loses its `file:///d:/` links (relative links instead) and its `Expense` and shared category sections.

## Capabilities

### New Capabilities
- `codebase-hygiene`: the repository holds no unused dependencies, code, tables, endpoints or stale documentation found in the audit.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `pom.xml`, `ServletInitializer.java`, `Expense.java`, `ExpenseRepository.java`, `InvestmentRequestVO`, `MarkSoldRequestVO`, `BalanceController`, `PortfolioService`, `BalanceSummaryVO`, `InvestmentVO`, `OpenApiConfiguration`, tenant and shared `V1` scripts.
- UI: `package.json`, `package-lock.json`, `balance.service.ts` and its spec, `imui/ref-images/`.
- Docs: `docs/database-schema.md`, `docs/low-level-design.md` (balance endpoints).
- Items already removed by other changes are not repeated here: Goals, Settings, `/expenses` and `/performance` routes (`show-real-dashboard-data`), the old route lists and `/api/v1/savings/**`, `/api/v1/portfolio/**` matchers (`fix-spa-routing`), duplicate investment fields (`fix-investment-summary`), transfer totals (`show-real-dashboard-data`), deprecated translation set-up (`speed-up-page-loads`), `ddl-auto` wording (`harden-secrets-and-config`).

## Out of scope

- Creating a tag that already exists answers 201 instead of 200: the UI treats both the same, and telling them apart needs new service code for no user benefit.
- `tax_profile` and `user_address` tables: used by code today; whether the product needs them is a separate decision.
