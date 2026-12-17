# Proposal

## Why

The UI started from a generic dashboard template, and the Overview still shows the template's invented content: a bar chart with fixed months (Feb '25 to Mar '26), a Goals card (Retirement 65%), spending categories with fixed percentages, "Investment Return +0.0%" and "Live / vs last month" badges, and a holdings donut whose arc is a fixed length (audit 1.3). About 13 buttons have no click handler (Last 30 Days, Export, Share Report, View Report, five "…" menus, As of Today, Export Statement, the notification bell), and Goals and Settings open a "coming soon" page (audit 1.4, 1.5). Recent Activity lists holdings, not activity (1.8). Amounts are formatted two ways and in western grouping (1,000,000 instead of 10,00,000) (3.1). A user who sees one invented number stops trusting every number, so this blocks launch.

Mio Wealth is a simple tracker of what an Indian person owns and owes, built only from what the user enters. The Overview should show exactly that, and nothing that pretends to be advice or a feature that isn't there.

## What Changes

- **Overview shows only the user's own data:**
  - Net worth, total assets (with the split between investments and savings written under it), total debts and investment return, each from an existing API.
  - "Income and spending": the last 6 months as bars from the existing `/cash-flow/trends` endpoint (already loaded, never used), plus this month's income, spending, amount saved and savings rate.
  - "Where your money is": assets grouped by category (Stocks, Mutual Funds, PPF, FD, …) as percentage bars, from the existing balance summary endpoint (`GET /balance/summary`), extended with totals per category.
  - "Spending by category": this month's expenses grouped by category. The cash-flow summary gains an `expenseByCategory` list.
  - "Recent activity": the latest 5 income, expense and transfer entries from the existing transactions endpoint.
  - Every card has an empty state that tells the user what to add and links to the page where they add it.
- **Remove** the Goals card, the template's SVG chart and donut, the tooltip that is always shown, the "Live" and "vs last month" badges, and their demo translation keys (Vanguard, Chase, Mortgage Payment, …).
- **Remove every button that does nothing:** Overview header (Last 30 Days, Export, Share Report), View Report, all "…" menus, Balance (As of Today, Export Statement), the header bell. Remove the "Live portfolio status" text on Balance.
- **Remove placeholder pages:** Goals and Settings routes, nav item and profile-menu item, `SectionPlaceholderComponent`, and the leftover `/expenses` and `/performance` redirects.
- **One money format:** register the `en-IN` locale as the app locale and format every amount as INR with Indian digit grouping (₹12,34,567). Delete `currencyCode`/`currencySymbol` from the environment files, `DashboardService` and the `data-table` input. Large amounts wrap inside their card instead of overflowing.
- The profile menu no longer shows a made-up fallback e-mail (`investor@miowealth.local`).
- **BREAKING (API)**: `CashFlowSummaryVO` replaces `totalTransferInflow` and `totalTransferOutflow` (always the same number) with `totalTransfer`, and adds `expenseByCategory`.

## Capabilities

### New Capabilities
- `overview-dashboard`: what the Overview page shows, where each number comes from, and what it shows when there is no data.
- `money-display`: how amounts are formatted across the app.

### Modified Capabilities
- `app-shell`: adds the rule that navigation shows only working pages and every control does something (the capability is introduced by `fix-mobile-layout`; this change adds requirements with new names).

## Impact

- UI: `dashboard-viewport` (template rewritten, smaller), `balance`, `top-menu`, `side-menu`, `app.routes.ts`, `app.config.ts`, `dashboard.service.ts`, `environment*.ts`, `data-table`, `cash-flow.service.ts` (one read method), `cash-flow.model.ts`, `en.json`; delete `section-placeholder/`.
- Server: `CashFlowSummaryVO`, `CashFlowAnalyticsServiceImpl.getSummary`, one new query in `CashTransactionRepository`; `BalanceMetricsVO` and `PortfolioServiceImpl.getSummaryMetrics`; `GET /balance` and its VO marked deprecated for a later cleanup.
- Docs: `docs/api-reference.md` (summary response).

## Out of scope

- Correct investment numbers (value, return %): `fix-investment-summary`. This change only displays the return the API gives.
- Savings and debt entry screens: `add-savings`, `add-debt-tracking`.
- Goals, a settings page, notifications, export and share: later, once real users ask.
- A chart library: simple bars in HTML and CSS are enough for 6 months of data.
- Any advice, projection or recommendation: Mio Wealth only shows what the user entered.
