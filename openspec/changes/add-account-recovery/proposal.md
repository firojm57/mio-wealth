# Proposal

## Why

There is no way back into an account after a forgotten password (audit 3.4). For a product that holds years of someone's financial records, "create a new account" is not an answer. The user's e-mail is stored only inside their own tenant schema, so the server cannot even find the account from an e-mail address today.

## What Changes

- **E-mail in the shared login table:**
  - sign-up stores the e-mail in `user_login`, unique regardless of letter case;
  - the columns go into the shared `V1` script directly, since nothing is released yet.
- **Forgot password:**
  - a "Forgot password?" link on the login page opens a page that asks for the e-mail;
  - the server always answers the same way, whether or not the e-mail is known;
  - if it is known, the server e-mails a single-use reset link valid for 30 minutes.
- **Reset password:**
  - the link opens a page to choose a new password (rules from `harden-auth`);
  - using the link sets the password, makes the link and any other open links unusable, and signs the account out everywhere: sessions issued before the change are refused.
- **E-mail sending over SMTP**, configured by environment variables. Without mail settings, the server logs that it could not send; in the `local` profile it logs the link, so developers can test.
- Requests are limited per e-mail and per IP address.

## Capabilities

### New Capabilities
- `account-recovery`: how a user who forgot their password regains access, and how the reset link is protected.

### Modified Capabilities
<!-- None. -->

## Impact

- Shared `V1` script edited: `user_login.email` (NOT NULL, unique on `lower(email)`), `user_login.password_changed_at`, and `user_login.reset_token_hash` / `reset_token_expires_at` for the one open reset link. Local databases are recreated.
- Server: `User` entity, `AuthServiceImpl` (store e-mail at sign-up), `AuthController` (two endpoints), new `PasswordResetService`, `JwtAuthenticationFilter` (refuse tokens issued before `password_changed_at`), `JwtTokenProvider` (read issued-at), `pom.xml` (`spring-boot-starter-mail`), `application.yml` (mail and `APP_BASE_URL`), `.env.example`.
- UI: login link, `forgot-password` and `reset-password` pages (public routes).
- Docs: `docs/security-architecture.md`, `docs/sequence-diagrams.md` (reset flow), `docs/api-reference.md`.
- Depends on `harden-auth` (password rule, `LoginAttemptLimiter`).

## Out of scope

- Changing the password while signed in, and changing the e-mail: later, with a settings page.
- Verifying the e-mail at sign-up: the reset link itself proves the address when it matters.
- Recovery by SMS or security questions.
- Choosing an e-mail provider: any SMTP service works (for example Amazon SES in Mumbai); the operator decides.
