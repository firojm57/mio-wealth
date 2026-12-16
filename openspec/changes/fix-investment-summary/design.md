# Design

## Context

`InvestmentServiceImpl.getInvestmentSummary()` loops over all holdings once and mixes held and sold amounts. `AssetServiceImpl` builds asset items from `getBuyingPrice()`. `markAsSold` builds a `CashTransactionRequestVO` for both gain and loss, both as INCOME, inside a `try/catch` that logs and continues. A second constructor exists only so code can build the service without `CashTransactionService`.

## Goals / Non-Goals

**Goals:** numbers a user can check by hand; one sale path; atomic sale.

**Non-Goals:** price feeds; tax statements; undo sale.

## Decisions

- **Keep the single loop in `getInvestmentSummary`**, fix what it adds up, and add `totalReturn`/`totalReturnPercentage`. Delete fields nobody reads (`profitLossPercentage`, `assetClassesCount`) instead of filling them.
- **Replace `InvestmentVO` with a lean `HoldingVO`; mark the old one deprecated.** `InvestmentVO` is not fit for reuse: it sends the sold flag twice (`isSold` and `sold`), aliases `amount` to `buyingPrice` and `symbol` to the category code or name, carries a constant `domain`, and has overlapping result fields (`profitLoss`, `unrealizedProfitLoss`, `returnPercentage`, `percentChange`, `currentPercentageChange`, `allocationPercentage`). New record `HoldingVO` in `vo/investment`: `id`, `name`, `categoryCode`, `categoryName`, `quantity`, `unitPrice`, `buyingPrice`, `percentChange`, `investmentDate`, `sold`, `sellingPrice`, `soldDate`, `currentValue` (held only), `gain` and `gainPercentage` (unrealized while held, realized once sold), `remarks`, `tags`. Every `/investments` endpoint returns it, built by one mapper in `InvestmentServiceImpl`. `InvestmentVO` gets `@Deprecated` and is deleted in a later cleanup with the other deprecated code.
- **One valuation method reused by both services.** Add `Investment.currentValue()` on the entity (cost × (1 + % change ÷ 100), `HALF_UP` to 2 places). `AssetServiceImpl` and the summary call it; no new service or utility class.
- **Sale path:** keep `markAsSold`. Reject when `investment.isSold()` with `ResponseStatusException(HttpStatus.CONFLICT)` (Spring's built-in, so no new exception class). Record the Capital Gains income entry only when proceeds > cost. Remove the `try/catch`: `markAsSold` is `@Transactional`, so a failure in `createTransaction` rolls back the sale too.
- **`updateInvestment` ignores sold state.** The request VO loses `isSold`/`sold`, `sellingPrice` and `soldDate`; the UI form loses the sold toggle and its fields. The Sell action in the table stays the only way to sell.
- **One constructor** with constructor injection; delete the `null` overload and the `cashTransactionService != null` check. Tests construct the service with a mock.

## Risks / Trade-offs

- [Removing the edit-form sold toggle removes a way to fix a wrong sale price] → deleting and re-adding is acceptable for launch; revisit if users ask.
- [API field removals] → nothing is released yet, so fields are removed in place and the UI changes in the same change; after release such changes follow the API rule in `openspec/config.yaml`.
