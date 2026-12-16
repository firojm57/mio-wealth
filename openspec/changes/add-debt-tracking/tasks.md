# Tasks

## 1. Server

- [x] 1.1 Add `getLiability(id)` and `updateLiability(id, request)` to `LiabilityService`/`LiabilityServiceImpl`; share one `apply` method with create that rejects non-LIABILITY categories (400); not found → `ResponseStatusException(NOT_FOUND)`; verify unit tests
- [x] 1.2 Add `GET` and `PUT /liabilities/{id}` to `BalanceController`; add `@DecimalMax("100")` on interest in `LiabilityRequestVO`; add `remarks` to `LiabilityItemVO`; verify with MockMvc: get, update, wrong category 400, unknown id 404

## 2. UI

- [x] 2.1 Add `updateLiability(id, payload)` to `BalanceService` (reloads liabilities and summary like `addLiability`); verify a unit test
- [x] 2.2 Rewrite the `debt` component: total debts card, `data-table` list with edit/delete actions, `modal-dialog` form with LIABILITY categories and `tag-input`, `confirm-dialog` for delete, empty state with Add debt; delete the placeholder markup
- [x] 2.3 Add `en.json` keys for the page; verify at 1366 px and 390 px
- [x] 2.4 Replace `debt.component.spec.ts` with tests for the empty state and a list with two debts; verify `npm test` passes

## 3. Docs

- [x] 3.1 Add the get and update liability endpoints and the `remarks` field to `docs/api-reference.md`; verify they match the controller
