# Design

## Context

`user_login` (public schema) holds user ID, password hash and tenant schema. The e-mail lives in `tenant_x.user_profile`. `JwtAuthenticationFilter` already loads the `User` row on every request to check the tenant, and `harden-auth` adds `LoginAttemptLimiter` and the password rule.

## Goals / Non-Goals

**Goals:** a standard, safe e-mail reset; no account enumeration; old sessions end after a reset.

**Non-Goals:** e-mail verification, SMS, in-app password change.

## Decisions

- **Edit the shared `V1` script, no new migration.** Before the first release, schema changes edit the existing `CREATE` statements (Firoj, Dec 14). The `user_login` definition gains `email VARCHAR(150) NOT NULL` (sign-up already requires it), a unique index on `lower(email)` and `password_changed_at TIMESTAMP`; `V1` also creates `password_reset_token(id, user_login_id, token_hash CHAR(64), expires_at, used_at)`. There are no old rows to backfill, so no copy-at-sign-in code. If this lands after the first release, it becomes a new versioned migration instead.
- **`PasswordResetService`, one new class** (nothing existing issues tokens or sends mail):
  - `requestReset(email, ip)` checks the limiter (3 per e-mail and 10 per IP per hour) and finds the user case-insensitively. If found, it creates 32 random bytes (`SecureRandom`), stores their SHA-256 hex and e-mails `APP_BASE_URL/reset-password?token=<raw>`.
  - `reset(rawToken, newPassword)` hashes the token, finds an unused, unexpired row and validates the password with the same rule as sign-up. It then updates the hash, sets `password_changed_at = now`, marks the token used and deletes the user's other tokens, all in one transaction.
  - The controller returns 202 with the same body for every `requestReset`, and 400 "This link is invalid or has expired" for any bad token.
- **Mail through Spring's `JavaMailSender`** (`spring-boot-starter-mail`), a plain-text message built in the service, no template engine. Missing `spring.mail.host` → the service logs "password reset e-mail not sent: mail is not configured" (and, only in the `local` profile, the link).
- **End old sessions by extending the filter.** `JwtAuthenticationFilter` already has the `User`; it refuses a token whose `iat` is before `password_changed_at`. `JwtTokenProvider` gains `getIssuedAt(token)`.
- **UI:** two small standalone pages styled like Login, using `AuthService` for the two calls. Routes `/forgot-password` and `/reset-password` have no guard. The server needs no route change after `fix-spa-routing`.

## Risks / Trade-offs

- [The reset link travels by e-mail] → single use, 30 minutes, only a hash is stored, and the user is told by e-mail that the password changed.
- [Local databases fail Flyway validation after the `V1` edit] → recreate them; only test accounts exist before launch.
- [Mail provider outage] → the request still answers 202; the failure is logged at error level for the operator.
