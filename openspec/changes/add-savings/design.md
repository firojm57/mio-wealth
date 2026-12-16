# Design

## Context

`Saving` entity, `SavingRepository`, eight SAVING categories and the read path in `AssetServiceImpl` exist. Nothing writes to `saving`. The Investments and Cash Flow pages already use the shared `data-table`, `modal-dialog`, `confirm-dialog` and `tag-input` components, and `CategoryService.loadCategories(domain)` returns categories per domain.

## Goals / Non-Goals

**Goals:** add/edit/delete saving accounts with the least new code; a page that matches Investments in look and behaviour.

**Non-Goals:** transaction history per account, interest maths, reminders.

## Decisions

- **Reuse:** `Saving` entity and `SavingRepository`; `FinancialCategoryRepository` to resolve the category (categories are seeded, so no insert); `AssetServiceImpl` for totals; in the UI `data-table`, `modal-dialog`, `confirm-dialog`, `tag-input`, `CategoryService`, `ToastService`, and `CashFlowService.loadSummary(year, month)` for "saved this month".
- **Edit the `saving` table in the tenant `V1` script**: `name` instead of `institution_name`, add `interest_rate NUMERIC(7,2)` and `maturity_date DATE` (both nullable), remove `account_number` and `action`. No `ALTER` script before the first release.
- **Calendar days are `DATE`; only moments get a timestamp.** `maturity_date` and the balance as-of date are days printed on a passbook or FD receipt, not moments. A `TIMESTAMPTZ` would store an invented time and convert across time zones, so 31 March in India could read as 30 March for a client or server in another zone. `DATE` maps to `LocalDate` and has no zone to get wrong. So `saving_date` changes from `TIMESTAMP ... DEFAULT CURRENT_TIMESTAMP` to `DATE NOT NULL DEFAULT CURRENT_DATE` in the same `V1` edit. Audit columns that record when a row changed (`created_at`) are moments and keep timestamp types.
- **Tags are stored as given; no `ensureTagsExist` call.** The `tag` table is per tenant and only feeds suggestions; the row keeps its own tag text, so nothing breaks if a tag is not in that table. The shared `tag-input` already creates a new tag through `POST /api/v1/tags` when the user types one, and any other client can do the same. This saves one query per tag on every save.
- **New code, kept small:** one `SavingController` (`/api/v1/savings`, five endpoints), one concrete `SavingService` class (no interface: one implementation, and Mockito mocks classes), records `SavingRequestVO` (Bean Validation: name required ≤150, category required, balance ≥ 0 and ≤ the money cap, interest 0–100, as-of date not in the future, maturity date optional) and `SavingVO`. The service checks the category's domain is SAVING and returns 400 otherwise. Not found returns 404 via `ResponseStatusException`.
- **UI page modelled on Investments, not copied from it:** list in `data-table`, one form in `modal-dialog`, delete with `confirm-dialog`. `SavingService` (Angular) holds a `savings` signal and a `total` `computed()`; after a change it reloads the list and the balance summary.
- **Navigation:** add "Savings" after Investments in `SideMenuComponent.navItems`; the route uses `authGuard` like the others.

## Risks / Trade-offs

- [Removing `account_number` loses any data in it] → no API or UI ever wrote it, and local databases are recreated anyway.
- [A concrete service differs from the interface+impl style elsewhere] → simpler for one implementation; `cleanup-dead-code` can align the others later if wanted.
