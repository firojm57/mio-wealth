# Proposal

## Why

The investment numbers a user sees are wrong in ways they will notice (audit 1.6):

- "Current portfolio value" adds the sale proceeds of holdings already sold to the value of holdings still held.
- The headline return % is the realized return only, so a portfolio that is up 20% on paper shows 0%.
- Total assets on Balance and Overview count investments at cost, not at their current value.
- Selling at a loss records the loss as **income** ("Realized Capital Loss" as an INCOME entry), which inflates income and the savings rate.
- Selling the same holding twice is accepted and records a second cash-flow entry; if recording the entry fails, the error is swallowed and the sale still succeeds.
- An investment can also be marked sold from the edit form, which skips the cash-flow entry, so the two ways of selling disagree.

## What Changes

- Define the summary once:
  - **Invested** = cost of holdings still held.
  - **Current value** = sum of each held holding's cost × (1 + its % change).
  - **Unrealized gain** = current value − invested.
  - **Realized gain** = sale proceeds − cost of sold holdings.
  - **Total return** = unrealized + realized, and **total return %** = total return ÷ cost of all holdings, held and sold.
- **BREAKING (API)**: `InvestmentSummaryVO` drops `profitLossPercentage` (a copy of the realized %) and the never-set `assetClassesCount`; adds `totalReturn` and `totalReturnPercentage`. The holdings endpoints return a new lean `HoldingVO` (one sold flag, one gain and one gain %, no aliases or constant fields) in place of `InvestmentVO`, which is marked deprecated for a later cleanup.
- Balance and Overview count held investments at current value.
- Selling has one path, the Sell action (`POST /investments/{id}/sold`):
  - a gain records one Capital Gains income entry; a loss records no income;
  - selling an already sold holding returns 409;
  - the sale and its cash-flow entry succeed or fail together.
- The edit form and `PUT` no longer change sold state or sale fields. The duplicate request fields `sold`/`isSold` and `currentPercentageChange`/`percentChange` collapse to one each.
- Remove the second `InvestmentServiceImpl` constructor that passes a `null` `CashTransactionService`, and the null checks it forced.

## Capabilities

### New Capabilities
- `investment-tracking`: how holdings are valued, how a sale is recorded, and what the investment summary reports.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `InvestmentServiceImpl`, `AssetServiceImpl`, `InvestmentSummaryVO`, new `HoldingVO`, `InvestmentVO` (deprecated), `InvestmentController` return types, `InvestmentRequestVO`, `UpdatePercentageRequestVO`.
- UI: Investments page summary cards, holdings table (reads `gain`/`gainPercentage`/`sold`) and edit form (sold toggle removed); `investment.model.ts`, `investment.service.ts`.
- Docs: `docs/api-reference.md` (summary and request fields), `docs/low-level-design.md` (investment service example).
- Depends on `use-decimal-amounts` (all arithmetic in `BigDecimal`).

## Out of scope

- Live market prices or NAV import: the user keeps updating % change by hand.
- Undoing a sale: delete and re-add the holding (and its income entry) for now.
- Tax reports (STCG/LTCG statements): the existing tax head on the income entry stays as is.
- Mapping not-found to 404: `harden-api-validation`.
