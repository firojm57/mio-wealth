# Proposal

## Why

The privacy notice from `add-legal-and-consent` promises users can get their data, correct it and have it erased, and India's DPDP Act gives them those rights. Today a user can edit their records but cannot download them, cannot change their name, e-mail or phone after sign-up, and cannot close their account: the only way out is to ask someone with database access. A person trusting an app with everything they own also wants to know they can take it with them or remove it.

## What Changes

- An **Account** page, opened from the profile menu, with three parts:
  - **Your details:** edit first, middle and last name, e-mail and mobile number.
  - **Download your data:** one file (JSON) with the profile and every investment, saving, debt, cash flow entry and category the user has.
  - **Delete account:** after typing the password again, the user's schema and sign-in record are removed for good, and they are signed out.
- New endpoints: `PUT /api/v1/users/profile`, `GET /api/v1/users/me/export`, `POST /api/v1/users/me/delete`.
- The privacy notice states that deleted data also leaves the backups within 14 days.
- The unused `user_address` table and `profile_picture` column go (nothing ever wrote them), so the profile and the download hold only real data.

## Capabilities

### New Capabilities
- `data-rights`: correcting profile details, downloading all of one's data, and deleting the account.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `UserController` (three endpoints), `UserProfileService` (update), new concrete `AccountDataService` (export and delete), new records `UserProfileUpdateVO`, `AccountExportVO`, `DeleteAccountRequestVO`; reuses `TenantProvisioningService.dropTenant` (from `harden-auth`), `InvestmentService.getInvestments`, `SavingService` (from `add-savings`), `LiabilityService.getLiabilities`, `CategoryService.getAllCategories`, and `CashTransactionService` (gains `getAllTransactions()`, reusing its `mapToResponse`).
- UI: new `account-page` component and route, top-menu profile link, `AuthService` (sign-out after delete), i18n.
- Docs: `docs/low-level-design.md` (endpoints), privacy notice text (backup retention).
- Builds on `harden-auth` (`dropTenant`), `add-savings`, `add-legal-and-consent` and `move-token-to-httponly-cookie` (clearing the session).

## Out of scope

- CSV or spreadsheet export: JSON holds everything and is one call; a spreadsheet export can follow if users ask.
- Changing the user ID: it names the account; changing it adds risk for little benefit.
- Nominating someone to act on the user's behalf: handled through the grievance contact in the privacy notice until volume justifies a screen.
- A grace period or undo after deletion: deletion is immediate after the password check; the confirmation dialog says so.
