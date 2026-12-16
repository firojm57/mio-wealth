# Tasks

## 1. Valuation

- [ ] 1.1 Add `Investment.currentValue()` (cost × (1 + % change ÷ 100), 2 places HALF_UP); verify unit test for +20%, −15% and 0%
- [ ] 1.2 Use `currentValue()` for held investments in `AssetServiceImpl`; verify balance total assets and net worth with a held investment at +20%

## 2. Summary

- [ ] 2.1 Rewrite the totals in `getInvestmentSummary` to the definitions in the spec; add `totalReturn` and `totalReturnPercentage`; delete `profitLossPercentage` and `assetClassesCount`; verify the "held and sold mix" scenario in a unit test
- [ ] 2.2 Add record `HoldingVO` (fields in design) and one mapper in `InvestmentServiceImpl`; return it from every `InvestmentController` endpoint and its OpenAPI schema; mark `InvestmentVO` `@Deprecated` with a note that a later cleanup deletes it; delete the `allocationPercentage` calculation; verify MockMvc tests that a held holding at +20% returns `currentValue`, `gain` and `gainPercentage`, a sold one returns its realized `gain`, and the JSON has no `isSold`, `amount`, `symbol` or `domain`

## 3. Selling

- [ ] 3.1 In `markAsSold` reject already sold holdings with `ResponseStatusException(CONFLICT)`; create the income entry only for a gain; remove the `try/catch`; verify tests for gain, loss, sell twice, and rollback when `createTransaction` throws
- [ ] 3.2 Remove sold state and sale fields from `InvestmentRequestVO` and `updateInvestment`/`createInvestment`; collapse `percentChange`/`currentPercentageChange` to `percentChange` in the request VOs and the entity; verify create and update tests
- [ ] 3.3 Delete the `InvestmentServiceImpl` constructor that passes `null` and the null check on `cashTransactionService`; verify the app context and tests build the service with one constructor

## 4. UI

- [ ] 4.1 Remove the sold toggle, sale price and sale date from the investment edit form and their handling in `investment.component.ts`; verify selling still works from the row's Sell action
- [ ] 4.2 Update `investment.model.ts` (holding model matches `HoldingVO`; delete the `isSold || sold` fallback) and the default summary in `investment.service.ts` to the new fields; show each row's `gain`/`gainPercentage` in the holdings table; show total return on the Investments page; verify the cards match the spec scenario
- [ ] 4.3 Update `investment.component.spec.ts`; verify `npm test` passes

## 5. Docs

- [ ] 5.1 Update investment summary, investment and request fields in `docs/api-reference.md`, and the `InvestmentServiceImpl` example in `docs/low-level-design.md`; verify field names match the VOs
