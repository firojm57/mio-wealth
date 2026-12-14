# Design

## Context

The audit (item 6.10, plus 2.7 and 3.5) listed the unused pieces. Each was checked against the code: no Java class references `Expense` or `ExpenseRepository` outside their own files; `FinancialCategory` maps to the tenant `category` table, so `public.financial_category` (created and seeded in shared `V1`) is never read; the POM has no `war` packaging, so `ServletInitializer` never runs; `JacksonConfiguration` registers `FlexibleLocalDateTimeDeserializer` for all `LocalDateTime` values; the Balance page calls `/balance/summary`, `/balance/assets` and `/balance/liabilities` in parallel while `/balance` returns all three in one response.

## Goals / Non-Goals

**Goals:** delete everything above with no change in what users see.

**Non-Goals:** refactoring code that is used, renaming packages.

## Decisions

1. **Delete, don't deprecate.** The only API client is the bundled UI, which is changed in the same pull request, so removed endpoints need no transition period.
2. **Drop the unused tables with migrations**, never by editing applied migrations: next tenant migration `DROP TABLE IF EXISTS expense;`, next shared migration `DROP TABLE IF EXISTS financial_category;`. Both are safe because no code reads or writes them; the pre-release backup from `setup-production-deployment` covers the unlikely case that someone needs the rows.
3. **Balance page reuses `loadBalanceSummary()`**, the method that already fills `assets`, `liabilities` and `summary` signals from `/balance`. Its three parallel calls become one.
4. **Licence text:** `OpenApiConfiguration` names "Proprietary" with no URL, matching `LICENSE`; the API docs are only enabled locally after `harden-auth`, so this is for developers.
5. **One pull request, ordered commits** (dependencies, server code, migrations, API and UI, docs), so each step can be reviewed and reverted on its own.

## Risks / Trade-offs

- A hidden reflection or configuration use of a deleted class would fail at start-up, not compile time; the context-load test and the e2e smoke test catch that.
- Dropping a table is irreversible without the backup; checked empty and unused before writing the migration.
