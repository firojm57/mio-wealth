# Design

## Context

`LiabilityServiceImpl` supports list, create and delete; `BalanceController` exposes them under `/api/v1/balance/liabilities`. `BalanceService` in the UI has `loadLiabilities`, `addLiability` and `deleteLiability`. The Debt page is static markup.

## Goals / Non-Goals

**Goals:** a usable Debt page with the least new code; edit support.

**Non-Goals:** EMI tracking, payoff projections, new endpoint paths.

## Decisions

- **Extend, don't add.** Add `getLiability(id)` and `updateLiability(id, request)` to `LiabilityService`/`LiabilityServiceImpl` and the two mappings to `BalanceController`. `LiabilityRequestVO` already validates amount (`@Positive`) and interest (`@PositiveOrZero`); add an upper bound of 100 for interest. Create and update share one private `apply(request, liability)` method that resolves the category and rejects a non-LIABILITY domain with 400. Not found uses `ResponseStatusException(NOT_FOUND)`.
- **UI reuses the pattern from Savings/Investments:** `data-table` for the list, `modal-dialog` form, `confirm-dialog` for delete, `tag-input`, `CategoryService.loadCategories('LIABILITY')`. `BalanceService` gains `updateLiability`; after any change it reloads liabilities and the summary, as `addLiability` already does.
- **Delete the placeholder markup**; the component's template is the list and the form only.

## Risks / Trade-offs

- [Two places list debts (Debt page and Balance page)] → Balance stays a read-only overview of assets and debts; Debt is where they are edited, and both read the same signals.
