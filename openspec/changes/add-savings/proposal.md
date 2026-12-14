# Proposal

## Why

Savings are a large part of what an Indian household owns: EPF, PPF, SSY, NPS, FDs, RDs, savings accounts and cash. The schema already has a `saving` table and eight saving categories, and Balance already adds savings into total assets, but there is no API or screen to add one (audit 1.7). A user who keeps most of their money in a PPF and two FDs sees a net worth that is wildly too low.

Firoj's product rule: savings are shown from the user's own data, either entered by the user or worked out from their income and spending.

## What Changes

- **Saving accounts the user adds:** a Savings page (in the navigation after Investments) to list, add, edit and delete saving accounts:
  - name (for example "SBI PPF");
  - saving category (EPF, PPF, SSY, NPS, FD, RD, Savings account, Cash, or a custom saving category);
  - current balance and the date it was last checked;
  - optional interest rate and maturity date;
  - remarks and tags.
- The page shows the total of all saving accounts and, from the user's income and spending, how much they saved this month.
- **API:** `GET/POST /api/v1/savings`, `GET/PUT/DELETE /api/v1/savings/{id}`. The category must be a SAVING category.
- **BREAKING (schema)**: the `saving` table in the tenant `V1` script gets `name` in place of `institution_name`, new `interest_rate` and `maturity_date` columns, and loses `account_number` and `action` (edited directly before the first release; local databases are recreated). Full account numbers are not needed for tracking and should not be stored; `action` was never used.
- Savings appear in Balance and Overview exactly as today (they already count in total assets), now with real entries.

## Capabilities

### New Capabilities
- `savings`: recording saving accounts and showing what the user has saved.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `Saving` entity, new `SavingController` and `SavingService`, request/response records in a new `vo/saving` package; `AssetServiceImpl` reads the renamed field.
- Tenant `V1` script, `saving` table (after `use-decimal-amounts` edits the same table).
- UI: new `savings` component and `saving.service.ts`, route `/savings`, nav item, `en.json` keys.
- Docs: `docs/api-reference.md` (savings endpoints), `docs/database-schema.md` (`saving` table).

## Out of scope

- Interest calculation, maturity reminders or projected balances: the user enters the balance they see; no projections (no advice).
- Deposits and withdrawals history per account: one current balance per account is enough for launch.
- Importing statements or linking bank accounts.
- Goals: removed by `show-real-dashboard-data`.
