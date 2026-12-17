# Tasks

## 1. Schema and entities

- [x] 1.1 Edit the shared `V1` script: `user_login.email NOT NULL` with unique index on `lower(email)`, `user_login.password_changed_at`, `reset_token_hash` and `reset_token_expires_at`; verify on a freshly created database
- [x] 1.2 Map the new columns on `User`; add the e-mail and reset-token finders to `UserRepository`; verify with the integration tests

## 2. Server

- [x] 2.1 Store the e-mail in `user_login` at sign-up (409 on a duplicate, case-insensitive); verify tests
- [x] 2.2 Add `PasswordResetService` (`requestReset`, `reset`) as designed, using `LoginAttemptLimiter` and the sign-up password rule; verify tests for known/unknown e-mail, expiry, reuse, other tokens removed
- [x] 2.3 Add `spring-boot-starter-mail`, mail and `APP_BASE_URL` settings (environment variables, empty by default) and the "not configured" log path; log the link only in the `local` profile; add the variables to `.env.example`; verify with a mocked `JavaMailSender`
- [x] 2.4 Add `POST /api/v1/auth/forgot-password` (202, no body, always) and `POST /api/v1/auth/reset-password` (204 or 400) to `AuthController`; verify with MockMvc
- [x] 2.5 Add `JwtTokenProvider.getIssuedAt` and refuse tokens issued before `password_changed_at` in `JwtAuthenticationFilter`; verify a token from before a reset gets 401

## 3. UI

- [x] 3.1 Add the "Forgot password?" link on Login, and `forgot-password` and `reset-password` pages using `AuthService`; add public routes; verify the full flow locally with the link from the log
- [x] 3.2 Add component specs for both pages (success and error states); verify `npm test` passes

## 4. Docs

- [x] 4.1 Add the reset flow to `docs/sequence-diagrams.md` and `docs/security-architecture.md`, and the endpoints to `docs/api-reference.md`; verify against the code
