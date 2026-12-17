# Tasks

## 1. Server

- [x] 1.1 Add `UserProfileUpdateVO` and `UserProfileService.updateProfile` (also updates `user_login.email`, 409 on a taken e-mail) and `PUT /api/v1/users/profile`; verify MockMvc tests for success, 400 and 409
- [x] 1.2 Add `CashTransactionService.getAllTransactions()`, then `AccountDataService.export` with `AccountExportVO` reusing the services' VOs, and `GET /api/v1/users/me/export` with the attachment header; verify a test with two users that each export holds only its own records
- [x] 1.3 Add `AccountDataService.delete` (password check, `user_login`, `dropTenant`) and `POST /api/v1/users/me/delete` clearing the session cookie; verify tests for wrong password (403, nothing deleted) and success (schema gone, login 401, same user ID can sign up again)

## 2. UI

- [x] 2.1 Add the Account page (details form, download link, delete dialog with password) with a lazy route and a link in the profile menu; verify by hand on laptop and phone width and with component tests for the form and dialog
- [x] 2.2 After a successful delete, clear the user and go to the login page with a message; verify manually

## 3. Docs

- [x] 3.1 Document the endpoints in `docs/low-level-design.md`, add the backup-retention sentence to the privacy notice, and add "after restoring a backup, re-drop schemas of accounts deleted since" to `docs/deployment.md`; verify against the code
