# Design

## Context

The audit (item 6.10, plus 2.7 and 3.5) listed the unused pieces. Each was checked against the code: no Java class references `Expense` or `ExpenseRepository` outside their own files; `FinancialCategory` maps to the tenant `category` table, so `public.financial_category` (created and seeded in shared `V1`) is never read; the POM has no `war` packaging, so `ServletInitializer` never runs; `JacksonConfiguration` registers `FlexibleLocalDateTimeDeserializer` for all `LocalDateTime` values; the Balance page calls `/balance/summary`, `/balance/assets` and `/balance/liabilities` in parallel while `/balance` returns all three in one response.

## Goals / Non-Goals

**Goals:** delete everything above with no change in what users see.

**Non-Goals:** refactoring code that is used, renaming packages.

## Decisions

1. **Delete, don't deprecate.** The only API client is the bundled UI, which is changed in the same pull request, so removed endpoints need no transition period.
2. **Delete the unused tables from the `V1` scripts.** Before the first release, schema changes edit the existing `CREATE` statements (Firoj, Dec 14): remove the `expense` `CREATE TABLE` and its index from tenant `V1`, and the `financial_category` `CREATE TABLE` and its seed `INSERT` from shared `V1`. No code reads or writes them. If this lands after the first release, it becomes new versioned `DROP TABLE IF EXISTS` migrations instead.
3. **Balance page reuses `loadBalanceSummary()`**, the method that already fills `assets`, `liabilities` and `summary` signals from `/balance`. Its three parallel calls become one.
4. **Licence text:** `OpenApiConfiguration` names "Proprietary" with no URL, matching `LICENSE`; the API docs are only enabled locally after `harden-auth`, so this is for developers.
5. **One pull request, ordered commits** (dependencies, server code, `V1` scripts, API and UI, docs), so each step can be reviewed and reverted on its own.

## Risks / Trade-offs

- A hidden reflection or configuration use of a deleted class would fail at start-up, not compile time; the context-load test and the e2e smoke test catch that.
- Local databases fail Flyway validation after the `V1` edit; developers recreate them.
