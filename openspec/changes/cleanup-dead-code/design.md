# Design

## Context

The audit (item 6.10, plus 2.7 and 3.5) listed the unused pieces. Each was checked against the code: no Java class references `Expense` or `ExpenseRepository` outside their own files; `FinancialCategory` maps to the tenant `category` table, so `public.financial_category` (created and seeded in shared `V1`) is never read; the POM has no `war` packaging, so `ServletInitializer` never runs; `JacksonConfiguration` registers `FlexibleLocalDateTimeDeserializer` for all `LocalDateTime` values; `/balance` repeats `/balance/summary`, `/balance/assets` and `/balance/liabilities` in one page-shaped response.

## Goals / Non-Goals

**Goals:** delete everything above with no change in what users see.

**Non-Goals:** refactoring code that is used, renaming packages.

## Decisions

1. **Delete what the launch changes deprecated, and delete outright what was never used.** The launch changes mark replaced endpoints and VOs `@Deprecated` instead of removing them (Firoj, Dec 16); this change removes them once nothing calls them. Code that was never used is deleted directly.
2. **Delete the unused tables from the `V1` scripts.** Before the first release, schema changes edit the existing `CREATE` statements (Firoj, Dec 14): remove the `expense` `CREATE TABLE` and its index from tenant `V1`, and the `financial_category` `CREATE TABLE` and its seed `INSERT` from shared `V1`. No code reads or writes them. If this lands after the first release, it becomes new versioned `DROP TABLE IF EXISTS` migrations instead.
3. **Keep the balance resources, delete the composite.** `/balance/summary` (totals and totals per category), `/balance/assets` and `/balance/liabilities` each serve one thing any client can use; the Balance page keeps calling them in parallel. The page-shaped `GET /balance` goes, with `getFullBalance`, `BalanceSummaryVO` and `loadBalanceSummary()`. Before deleting, `grep` for `@Deprecated` and `@deprecated` to catch anything else the launch changes marked.
4. **Licence text:** `OpenApiConfiguration` names "Proprietary" with no URL, matching `LICENSE`; the API docs are only enabled locally after `harden-auth`, so this is for developers.
5. **Sweep for anything left from tags.** `remove-tags` (merged in #68) deleted the tag table, columns, service, API and UI. Before this change is applied, search server code, UI code, SQL, i18n files and docs, case-insensitive, for `tag` as a whole word or prefix (`TagService`, `TagVO`, `tags`, `tag-input`, `TAGS`), ignoring Swagger's unrelated `@Tag` annotation. Anything left is deleted, with the build and both test suites as the check that nothing still used it. At the time of writing the search finds nothing in code; only other after-launch specs mentioned tags, and they were fixed in this pull request.
6. **One pull request, ordered commits** (dependencies, server code, `V1` scripts, API and UI, docs), so each step can be reviewed and reverted on its own.

## Risks / Trade-offs

- A hidden reflection or configuration use of a deleted class would fail at start-up, not compile time; the context-load test and the e2e smoke test catch that.
- Local databases fail Flyway validation after the `V1` edit; developers recreate them.
