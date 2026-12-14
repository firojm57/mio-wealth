# Tasks

## 1. Server

- [ ] 1.1 Delete `mysql-connector-j` and `h2` from `pom.xml`; verify `./mvnw dependency:tree` has neither and tests pass
- [ ] 1.2 Delete `ServletInitializer`, `Expense`, `ExpenseRepository` and the redundant `@JsonDeserialize` annotations (and their imports); verify `./mvnw verify` and a request with each accepted date format still parses
- [ ] 1.3 Remove the `expense` table and index from tenant `V1` and the `financial_category` table and seed from shared `V1`; verify on a freshly created database that both tables are absent and sign-up still works

## 2. API and UI

- [ ] 2.1 Delete `GET /balance/summary` and `GET /balance/assets` and the service methods only they use; make the Balance page use `loadBalanceSummary()` and delete `loadSummary`/`loadAssets`; verify the Balance page shows the same figures and its spec passes
- [ ] 2.2 Delete the `predeploy`/`deploy` scripts, the `gh-pages` dependency and `imui/ref-images/`; verify `npm ci && npm run build` succeed

## 3. Docs

- [ ] 3.1 Set the licence in `OpenApiConfiguration` to "Proprietary"; replace `file:///d:/...` links with relative links and remove the `Expense` and shared category sections in `docs/database-schema.md`; update balance endpoints in `docs/low-level-design.md`; verify `grep -rn "file:///\|Apache 2.0" docs server/src` finds nothing
