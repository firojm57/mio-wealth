# Tasks

## 1. Schema

- [x] 1.1 In the tenant `V1` script's `saving` table, rename `institution_name` to `name`, add `interest_rate NUMERIC(7,2)` and `maturity_date DATE`, change `saving_date` to `DATE NOT NULL DEFAULT CURRENT_DATE`, and remove `account_number` and `action`; verify on a recreated local database that a new user's `saving` table has these columns

## 2. Server

- [x] 2.1 Update `Saving` (rename field, add the two fields, `savingDate` and `maturityDate` as `LocalDate`, remove the dropped ones) and `AssetServiceImpl`; verify balance totals still include savings
- [x] 2.2 Add records `SavingRequestVO` (Bean Validation as in design) and `SavingVO` in `vo/saving`
- [x] 2.3 Add `SavingService` (list newest first, get, create, update, delete; category must be SAVING → 400; not found → 404; tags stored as given, with no tag-table lookup); verify unit tests for each rule
- [x] 2.4 Add `SavingController` at `/api/v1/savings` with OpenAPI annotations like the other controllers; verify with MockMvc: create, list, update, delete, wrong category 400, unknown id 404, no token 401

## 3. UI

- [x] 3.1 Add `saving.model.ts` and `saving.service.ts` (signal list, `total` computed, CRUD that reloads list and balance summary); verify a unit test
- [x] 3.2 Add the `savings` component: total savings and saved-this-month cards (reusing `CashFlowService.loadSummary` for the current month), `data-table` list with edit/delete actions, `modal-dialog` form with category from `CategoryService.loadCategories('SAVING')`, `tag-input`, `confirm-dialog` for delete; empty state with an Add button
- [x] 3.3 Add route `/savings` with `authGuard` and the "Savings" nav item after Investments; add `en.json` keys; verify on laptop and at 390 px
- [x] 3.4 Add a component spec for the empty state and for a list with two accounts; verify `npm test` passes

## 4. Docs

- [x] 4.1 Add the savings endpoints to `docs/api-reference.md` and update the `saving` table in `docs/database-schema.md`; verify they match the code
