# Proposal

## Why

The Debt page is still the template's "Coming Soon" placeholder. The backend can already create, list and delete debts (`/api/v1/balance/liabilities`), and `BalanceService.addLiability`/`deleteLiability` exist in the UI, but no screen calls them and a debt cannot be edited at all. Home, vehicle, education and personal loans and credit card dues are part of what an Indian household tracks; without them net worth is overstated.

## What Changes

- Replace the Debt placeholder with a working page: total debts, a list of debts (name, type, outstanding amount, interest rate), and add, edit and delete.
- Extend the existing liabilities API with `GET /api/v1/balance/liabilities/{id}` and `PUT /api/v1/balance/liabilities/{id}`; responses include `remarks`.
- The category of a debt must be a LIABILITY category (home loan, vehicle loan, personal loan, education loan, credit card, or a custom one).
- Reuse `BalanceService` in the UI, extended with `updateLiability`; delete the placeholder markup.

## Capabilities

### New Capabilities
- `debts`: recording the user's loans and dues and counting them in what they owe.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `BalanceController` (two endpoints), `LiabilityService`/`LiabilityServiceImpl` (get, update, category check), `LiabilityItemVO` (`remarks`).
- UI: `debt` component rewritten; `balance.service.ts` (`updateLiability`); `en.json`.
- Docs: `docs/api-reference.md` (liability endpoints).

## Out of scope

- EMI schedules, payoff plans or interest calculations: the user enters the outstanding amount they see; no advice.
- Moving the endpoints from `/balance/liabilities` to a new `/debts` path: the existing path works and the UI already uses it.
- Linking a debt to the asset it financed (home loan to property).
