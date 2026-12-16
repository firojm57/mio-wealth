# Design

## Context

`user_login` (public schema) holds user ID, password hash and tenant schema. The e-mail lives in `tenant_x.user_profile`. `JwtAuthenticationFilter` already loads the `User` row on every request to check the tenant, and `harden-auth` adds `LoginAttemptLimiter` and the password rule.

## Goals / Non-Goals

**Goals:** a standard, safe e-mail reset; no account enumeration; old sessions end after a reset.

**Non-Goals:** e-mail verification, SMS, in-app password change.

## Decisions

- **Edit the shared `V1` script, no new migration.** Before the first release, schema changes edit the existing `CREATE` statements (Firoj, Dec 14). The `user_login` definition gains `email VARCHAR(150) NOT NULL` (sign-up already requires it) with a unique index on `lower(email)`, `password_changed_at TIMESTAMPTZ`, and the one open reset link as `reset_token_hash CHAR(64) UNIQUE` and `reset_token_expires_at TIMESTAMPTZ`. No separate token table: one open link per account is enough, a new request replaces it and a reset clears it, so "single use" and "other links stop working" need no extra rows or `used_at`. There are no old rows to backfill. If this lands after the first release, it becomes a new versioned migration instead.
- **`PasswordResetService`, one new class** (nothing existing issues tokens or sends mail):
  - `requestReset(email, ip)` checks `LoginAttemptLimiter` (10 per IP per hour answers 429; past 3 per e-mail per hour it sends nothing) and finds the user case-insensitively. If found, it creates 32 random bytes (`SecureRandom`), stores their SHA-256 hex with a 30-minute expiry and e-mails `APP_BASE_URL/reset-password?token=<raw>`.
  - `reset(rawToken, newPassword)` hashes the token, finds the unexpired row and checks the sign-up password rules. It then updates the hash, sets `password_changed_at = now`, clears the link and the user's failed sign-in count, all in one transaction, and e-mails a "password was changed" notice.
  - The controller returns 202 with no body for every `requestReset`, 204 for a reset, and 400 "This link is invalid or has expired" for any bad token.
  - `LoginAttemptLimiter` takes the window per call, so the same class serves the 15-minute sign-in limits and the hourly reset limits.
- **Mail through Spring's `JavaMailSender`** (`spring-boot-starter-mail`), a plain-text message built in the service, no template engine. Mail is sent in the background so the answer takes the same time either way. Missing `SPRING_MAIL_HOST`, `MAIL_FROM` or `APP_BASE_URL` → the service logs "password reset e-mail not sent: mail is not configured". The link is logged only when `app.mail.log-reset-links` is true, which only the `local` profile sets.
- **End old sessions by extending the filter.** `JwtAuthenticationFilter` already has the `User`; it refuses a token whose `iat` is before `password_changed_at`. `JwtTokenProvider` gains `getIssuedAt(token)`.
- **UI:** two small standalone pages styled like Login, using `AuthService` for the two calls. Routes `/forgot-password` and `/reset-password` have no guard. The server needs no route change after `fix-spa-routing`.

## Risks / Trade-offs

- [The reset link travels by e-mail] → single use, 30 minutes, only a hash is stored, and the user is told by e-mail that the password changed.
- [Local databases fail Flyway validation after the `V1` edit] → recreate them; only test accounts exist before launch.
- [Mail provider outage] → the request still answers 202; the failure is logged at error level for the operator.
