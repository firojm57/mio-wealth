# Tasks

## 1. Server: cash-flow summary

- [x] 1.1 Add a JPQL query to `CashTransactionRepository` summing EXPENSE amounts by `category.code`/`category.name` between two dates; verify with a repository or service test
- [x] 1.2 Add record `CategoryAmountVO(code, name, amount)` in `vo/cashflow`; extend `CashFlowSummaryVO` with `expenseByCategory` (largest first) and replace `totalTransferInflow`/`totalTransferOutflow` with `totalTransfer`; verify `CashFlowAnalyticsServiceImpl.getSummary` unit test for a month with two categories
- [x] 1.3 Extend `BalanceMetricsVO` with `assetsByCategory` (reusing `CategoryAmountVO`, largest first) filled in `PortfolioServiceImpl.getSummaryMetrics`; verify a unit test with two categories
- [x] 1.4 Mark `GET /balance`, `PortfolioService.getFullBalanceSummary`, `BalanceSummaryVO` and `BalanceService.loadBalanceSummary()` deprecated (`@Deprecated`, JSDoc `@deprecated`, and `deprecated = true` on the OpenAPI operation); verify the build has no new callers of them
- [x] 1.5 Update the summary responses in `docs/api-reference.md` and mark `GET /balance` deprecated there; verify field names match the VOs

## 2. Money format

- [x] 2.1 Register `en-IN` (`registerLocaleData`) and provide `LOCALE_ID` `'en-IN'` in `app.config.ts`; verify 1000000 renders as ₹10,00,000
- [x] 2.2 Replace every `currency:dashboardService.currencyCode()` and `currencyCode` input with `currency:'INR'`; replace `currencySymbol()` labels with "₹"; delete `currencyCode`/`currencySymbol` from `environment*.ts`, `DashboardService` and `DataTableComponent`; verify `grep -rn currencyCode imui/src` is empty and `ng build` passes
- [x] 2.3 Let amount text wrap in cards (`break-words`/`min-w-0`); verify ₹1,25,00,00,000 fits the Net worth card at 360 px

## 3. Overview

- [x] 3.1 In `DashboardViewportComponent` load `balanceService.loadSummary()`, `cashFlowService.loadSummary(year, month)` for the current month, `loadTrends(6)`, the investment summary and recent entries (no holdings list); add `computed()` values for the asset split, bar heights and savings figures; delete getters no longer used
- [x] 3.2 Add `CashFlowService.recent(size)` returning `GET /cash-flow/transactions?size={size}` without setting the Cash Flow page's signals; verify a unit test
- [x] 3.3 Rewrite the template: headline cards, 6-month income/spending bars with real month labels and this month's saved amount and rate, "Where your money is", "Spending by category", "Recent activity"; each card with an empty state linking to its page; verify with a seeded user and with an empty user
- [x] 3.4 Delete the SVG chart, the always-on tooltip, the donut, the Goals card, the "Live"/"vs last month" badges and the header buttons; verify no `<button>` without `(click)` or `routerLink` remains in the template

## 4. Dead controls and placeholder pages

- [x] 4.1 Delete "As of Today", "Export Statement" and "Live portfolio status" from `balance.component.html`
- [x] 4.2 Delete the bell and the Settings menu item from `top-menu`; delete `selectSettings()` and the `investor@miowealth.local` fallback; verify the profile menu shows the real e-mail or none
- [x] 4.3 Delete the `goals`, `settings`, `expenses` and `performance` routes, the Goals nav item and `components/section-placeholder/`; verify `/goals` opens Overview
- [x] 4.4 Delete unused `DASHBOARD.*` and `NAV.GOALS`/`NAV.SETTINGS` keys from `en.json`; verify with a grep that every remaining key is used
- [x] 4.5 Verify across all templates that every `<button>` has `(click)`, `type="submit"` or `routerLink`

## 5. Tests and docs

- [x] 5.1 Update `dashboard-viewport.component.spec.ts` to assert headline values and empty states from mocked services; verify `npm test` passes
- [x] 5.2 Update `balance.component.spec.ts` and any spec that referenced removed buttons or `currencyCode`; verify `npm test` passes
- [x] 5.3 Check `docs/` for mentions of Goals, Settings or the removed routes and update them; verify with grep
