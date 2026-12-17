# Tasks

## 1. Server

- [x] 1.1 Delete `mysql-connector-j` and `h2` from `pom.xml`; verify `./mvnw dependency:tree` has neither and tests pass
- [x] 1.2 Delete `ServletInitializer`, `Expense`, `ExpenseRepository` and the redundant `@JsonDeserialize` annotations (and their imports); verify `./mvnw verify` and a request with each accepted date format still parses
- [x] 1.3 Remove the `expense` table and index from tenant `V1` and the `financial_category` table and seed from shared `V1`; verify on a freshly created database that both tables are absent and sign-up still works

## 2. API and UI

- [x] 2.1 Delete everything marked deprecated by the launch changes: `GET /balance`, `PortfolioService.getFullBalance`, `BalanceSummaryVO`, `BalanceService.loadBalanceSummary()`, `InvestmentVO`, and anything else `grep -rn "@Deprecated\|@deprecated" server/src imui/src` finds; verify that grep is empty, `GET /balance` answers 404, and the Balance page and its spec still pass
- [x] 2.2 Search server, UI, SQL, i18n and docs for leftover tag references (`TagService`, `TagVO`, `tags`, `tag-input`, `TAGS`; Swagger's `@Tag` excluded) and delete any found; verify the search is empty, `./mvnw verify`, `npx ng test --watch=false` and `npm run build` pass
- [x] 2.3 Delete the `predeploy`/`deploy` scripts, the `gh-pages` dependency and `imui/ref-images/`; verify `npm ci && npm run build` succeed

## 3. Docs

- [x] 3.1 Set the licence in `OpenApiConfiguration` to "Proprietary"; replace `file:///d:/...` links with relative links and remove the `Expense` and shared category sections in `docs/database-schema.md`; update balance endpoints in `docs/low-level-design.md`; verify `grep -rn "file:///\|Apache 2.0" docs server/src` finds nothing
