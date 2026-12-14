# Design

## Context

`Saving` entity, `SavingRepository`, eight SAVING categories and the read path in `AssetServiceImpl` exist. Nothing writes to `saving`. The Investments and Cash Flow pages already use the shared `data-table`, `modal-dialog`, `confirm-dialog` and `tag-input` components, and `CategoryService.loadCategories(domain)` returns categories per domain.

## Goals / Non-Goals

**Goals:** add/edit/delete saving accounts with the least new code; a page that matches Investments in look and behaviour.

**Non-Goals:** transaction history per account, interest maths, reminders.

## Decisions

- **Reuse:** `Saving` entity and `SavingRepository`; `FinancialCategoryRepository` to resolve the category; `TagService.ensureTagsExist(tags, "SAVING")`; `AssetServiceImpl` for totals; in the UI `data-table`, `modal-dialog`, `confirm-dialog`, `tag-input`, `CategoryService`, `ToastService`, and `CashFlowService.loadSummary(year, month)` for "saved this month".
- **Extend the schema with one migration**: rename `institution_name` → `name`, add `interest_rate NUMERIC(7,2)` and `maturity_date DATE` (both nullable), drop `account_number` and `action`. Dates use `DATE` for `maturity_date`; the existing `saving_date` stays as "balance as of".
- **New code, kept small:** one `SavingController` (`/api/v1/savings`, five endpoints), one concrete `SavingService` class (no interface: one implementation, and Mockito mocks classes), records `SavingRequestVO` (Bean Validation: name required ≤150, category required, balance ≥ 0 and ≤ the money cap, interest 0–100, as-of date not in the future, maturity date optional) and `SavingVO`. The service checks the category's domain is SAVING and returns 400 otherwise. Not found returns 404 via `ResponseStatusException`.
- **UI page modelled on Investments, not copied from it:** list in `data-table`, one form in `modal-dialog`, delete with `confirm-dialog`. `SavingService` (Angular) holds a `savings` signal and a `total` `computed()`; after a change it reloads the list and the balance summary.
- **Navigation:** add "Savings" after Investments in `SideMenuComponent.navItems`; the route uses `authGuard` like the others.

## Risks / Trade-offs

- [Dropping `account_number` loses any data in it] → no API or UI ever wrote it, so every row is empty; the migration drops it without copying.
- [A concrete service differs from the interface+impl style elsewhere] → simpler for one implementation; `cleanup-dead-code` can align the others later if wanted.
