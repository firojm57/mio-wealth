# Design

## Context

`UserController` has only `GET /api/v1/users/profile`. The profile lives in the tenant `user_profile` table; the sign-in record (`user_login`) lives in the shared schema. Each user's records are in their own schema, so dropping that schema removes all of them at once. `harden-auth` adds `TenantProvisioningService.dropTenant(schema)` for failed sign-ups. Services already return VOs for each record type: `InvestmentService.getInvestments()`, `LiabilityService.getLiabilities()`, `CategoryService.getAllCategories()`, and `SavingService` from `add-savings`.

## Goals / Non-Goals

**Goals:** the three rights with the fewest new pieces, reusing the existing services and VOs so the export matches what the API returns.

**Non-Goals:** background export jobs, soft delete, admin tooling.

## Decisions

1. **Profile update extends what exists.** `UserProfileService` gains `updateProfile(userId, UserProfileUpdateVO)`; the record carries the five editable fields with the same validation as sign-up (`harden-api-validation` bounds). The e-mail used for password reset (`user_login.email` from `add-account-recovery`) is updated in the same transaction, keeping one e-mail per user, and the unique-email check returns 409 when taken.
2. **Export reuses the services' VOs**, so its format is the API's format and needs no new mapping. A new concrete `AccountDataService.export(userId)` builds `record AccountExportVO(Instant exportedAt, String userId, UserProfileVO profile, List<HoldingVO> investments, List<SavingVO> savings, List<LiabilityItemVO> debts, List<CashTransactionResponseVO> transactions, List<CategoryVO> categories)`. Transactions come from a new `CashTransactionService.getAllTransactions()` (repository `findAll` sorted by date, mapped with the existing private `mapToResponse`), the one extension needed. The controller returns it with `Content-Disposition: attachment; filename="mio-wealth-<userId>-<yyyy-MM-dd>.json"`. Expected size at launch is small (thousands of rows), so one in-memory response is fine.
3. **Delete with password re-check, in one service method.** `AccountDataService.delete(userId, password)` verifies the password with the existing `PasswordEncoder` (403 when wrong), deletes the shared `user_login` row (which also holds any open reset link), then calls `dropTenant`. Wrong passwords count toward the same per-user limit as failed sign-ins, so a stolen session cannot guess the password here. If dropping the schema fails after the login row is gone, the error is logged with the schema name for the operator to drop by hand; the user can no longer sign in either way, which is the outcome they asked for. The controller clears the session cookie, as logout does.
4. **POST for delete, not DELETE with a body**, because some clients and proxies drop bodies on DELETE and the password must be sent.
5. **One Account page** with three sections instead of three pages, reusing `modal-dialog`/`confirm-dialog` for the delete confirmation, which asks for the password and explains that deletion is permanent. The download uses the browser's file download via an anchor to the export URL (the session cookie is sent automatically).

## Risks / Trade-offs

- Deleted data remains in backups for up to 14 days; the notice says so, and restoring a backup after a deletion request must drop that user's schema again (noted in `docs/deployment.md`).
- A stolen session could download all data; the export requires a valid session only, same as viewing the pages. Acceptable because the pages already show everything; the password check protects the irreversible action.
