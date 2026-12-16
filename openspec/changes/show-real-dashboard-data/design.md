# Design

## Context

`DashboardViewportComponent` already loads the balance summary, holdings, the cash-flow summary and 6-month trends, but its template ignores most of it and draws template content instead. The cash-flow summary is loaded without a month, so it returns all-time totals. Amounts use `currency:'INR'` in some places and `currency:dashboardService.currencyCode()` in others, with Angular's default `en-US` locale.

## Goals / Non-Goals

**Goals:** every number on screen traceable to the user's entries; no control without an action; one money format; a smaller template.

**Non-Goals:** new analytics, charts library, goals, settings, notifications.

## Decisions

- **Reuse an endpoint only if its response is lean; otherwise deprecate it and write a lean one.** Checked Dec 16:
  - `GET /cash-flow/trends` (month, income, expense, net) and `GET /cash-flow/summary` (totals) are lean: reuse through `CashFlowService.loadTrends(6)` and `loadSummary(year, month)` with the current month.
  - `GET /cash-flow/transactions` returns the transaction resource itself, which any client listing entries needs: reuse with `size=5` (sorted by date, newest first). Extend `CashFlowService` with one method `recent(size)` that returns the page without touching the Cash Flow page's shared signals.
  - `GET /balance/summary` (four totals) is lean: reuse through `BalanceService.loadSummary()`, and extend `BalanceMetricsVO` with `assetsByCategory` so the page never downloads every holding.
  - `GET /balance` is fat: every asset and liability with per-row fields (quantity, unit price, symbol, tags, dates) only to draw totals. Nothing calls it today. Mark the endpoint, `PortfolioService.getFullBalanceSummary`, `BalanceSummaryVO` and `BalanceService.loadBalanceSummary()` `@Deprecated` (JSDoc `@deprecated` in the UI); a later cleanup deletes them.
  - The holdings list (`GET /investments`, `InvestmentVO`) is not used by this page any more; the page reads the investment summary (fixed by `fix-investment-summary`).
- **Extend `BalanceMetricsVO`, don't add an endpoint.** Add `assetsByCategory: List<CategoryAmountVO>` (largest first), summed in `PortfolioServiceImpl.getSummaryMetrics` from the asset values it already reads. The investments/savings split is the investment summary's current value against total assets; no extra field.
- **Extend `CashFlowSummaryVO`, don't add an endpoint.** Add `expenseByCategory: List<CategoryAmountVO(code, name, amount)>` filled by one JPQL group-by on `CashTransaction.category` for EXPENSE in the requested period. Replace the two identical transfer fields with `totalTransfer`. `CategoryAmountVO` is a record in the existing `vo/cashflow` package, also used by `BalanceMetricsVO`.
- **Bars are plain HTML/CSS.** Heights or widths are a percentage of the largest value, computed in the component. A month with no data shows an empty bar, not a fake one. This replaces ~150 lines of hard-coded SVG.
- **Money format through Angular's locale, not a new pipe.** `registerLocaleData(localeEnIn)` and `{ provide: LOCALE_ID, useValue: 'en-IN' }` in `app.config.ts`; templates use `currency:'INR':'symbol':'1.0-0'` (whole rupees on cards and tables). Delete `currencyCode`/`currencySymbol` from `environment*.ts`, `DashboardService` and `DataTableComponent`. Input labels use a literal "₹". Alternative considered: a custom `inr` pipe; rejected as new code for what the built-in pipe does with the right locale.
- **Delete, don't hide.** Dead buttons, the Goals card, placeholder routes, `SectionPlaceholderComponent`, route aliases, unused translation keys and the Settings menu item are removed from the code, not toggled off.

## Risks / Trade-offs

- [Removing `totalTransferInflow`/`totalTransferOutflow` changes the API] → nothing is released yet, so the field is replaced in place; after release such changes follow the API rule in `openspec/config.yaml` (additive only, or deprecate first).
- [Users bookmarked `/goals`, `/settings`, `/expenses` or `/performance`] → the `**` route sends them to Overview.
- [Whole-rupee display hides paise] → detail tables that need paise (cash-flow entries) keep `'1.2-2'`; cards use `'1.0-0'`.
