# Tasks

## 1. Valuation

- [ ] 1.1 Add `Investment.currentValue()` (cost × (1 + % change ÷ 100), 2 places HALF_UP); verify unit test for +20%, −15% and 0%
- [ ] 1.2 Use `currentValue()` for held investments in `AssetServiceImpl`; verify balance total assets and net worth with a held investment at +20%

## 2. Summary

- [ ] 2.1 Rewrite the totals in `getInvestmentSummary` to the definitions in the spec; add `totalReturn` and `totalReturnPercentage`; delete `profitLossPercentage` and `assetClassesCount`; verify the "held and sold mix" scenario in a unit test
- [ ] 2.2 Delete `allocationPercentage` from `InvestmentVO` and its calculation in `getInvestments`; verify no UI reference remains

## 3. Selling

- [ ] 3.1 In `markAsSold` reject already sold holdings with `ResponseStatusException(CONFLICT)`; create the income entry only for a gain; remove the `try/catch`; verify tests for gain, loss, sell twice, and rollback when `createTransaction` throws
- [ ] 3.2 Remove sold state and sale fields from `InvestmentRequestVO` and `updateInvestment`/`createInvestment`; collapse `percentChange`/`currentPercentageChange` to `percentChange` in the request VOs and the entity; verify create and update tests
- [ ] 3.3 Delete the `InvestmentServiceImpl` constructor that passes `null` and the null check on `cashTransactionService`; verify the app context and tests build the service with one constructor

## 4. UI

- [ ] 4.1 Remove the sold toggle, sale price and sale date from the investment edit form and their handling in `investment.component.ts`; verify selling still works from the row's Sell action
- [ ] 4.2 Update `investment.model.ts` and the default summary in `investment.service.ts` to the new fields; show total return on the Investments page; verify the cards match the spec scenario
- [ ] 4.3 Update `investment.component.spec.ts`; verify `npm test` passes

## 5. Docs

- [ ] 5.1 Update investment summary, investment and request fields in `docs/api-reference.md`, and the `InvestmentServiceImpl` example in `docs/low-level-design.md`; verify field names match the VOs
