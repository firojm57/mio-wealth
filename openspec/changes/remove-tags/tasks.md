# Tasks

## 1. Server

- [x] 1.1 Remove the `tag` table, its seed rows and index, and the five `tags` columns from the tenant `V1` script; verify a new schema has neither
- [x] 1.2 Delete `TagController`, `TagService`, `TagServiceImpl`, `TagRepository`, `Tag`, `vo/tag` and `TagServiceTest`; remove `tags` from entities, VOs, services and the cash-flow search; verify the backend compiles and all tests pass
- [x] 1.3 Verify a cash entry saved with `tags` succeeds and the response has no `tags`

## 2. UI

- [x] 2.1 Delete `tag-input`, `tag.service.ts` and `tag.model.ts`; remove the tag picker and chips from the Investments, Savings, Debt and Cash Flow pages and the Balance page, `tags` from the models and the unused `TAGS` labels; verify UI tests and the production build pass

## 3. Docs

- [x] 3.1 Remove tags from `README.md`, `docs/api-reference.md`, `docs/database-schema.md`, `docs/low-level-design.md` and `docs/high-level-architecture.md`, and from the other changes in this PR
