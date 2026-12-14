# Tasks

## 1. Schema and entities

- [ ] 1.1 Add a shared migration: `user_login.email` with unique index on `lower(email)` (nullable), `user_login.password_changed_at`, table `password_reset_token`; verify on an existing database
- [ ] 1.2 Map the new columns on `User`; add `PasswordResetToken` entity and repository; verify repository tests

## 2. Server

- [ ] 2.1 Store the e-mail in `user_login` at sign-up (409 on a duplicate, case-insensitive); copy it from the profile at sign-in when missing; verify tests
- [ ] 2.2 Add `PasswordResetService` (`requestReset`, `reset`) as designed, using `LoginAttemptLimiter` and the sign-up password rule; verify tests for known/unknown e-mail, expiry, reuse, other tokens removed
- [ ] 2.3 Add `spring-boot-starter-mail`, mail and `APP_BASE_URL` settings (environment variables, empty by default) and the "not configured" log path; log the link only in the `local` profile; add the variables to `.env.example`; verify with a mocked `JavaMailSender`
- [ ] 2.4 Add `POST /api/v1/auth/forgot-password` (202, same body always) and `POST /api/v1/auth/reset-password` (204 or 400) to `AuthController`; verify with MockMvc
- [ ] 2.5 Add `JwtTokenProvider.getIssuedAt` and refuse tokens issued before `password_changed_at` in `JwtAuthenticationFilter`; verify a token from before a reset gets 401

## 3. UI

- [ ] 3.1 Add the "Forgot password?" link on Login, and `forgot-password` and `reset-password` pages using `AuthService`; add public routes; verify the full flow locally with the link from the log
- [ ] 3.2 Add component specs for both pages (success and error states); verify `npm test` passes

## 4. Docs

- [ ] 4.1 Add the reset flow to `docs/sequence-diagrams.md` and `docs/security-architecture.md`, and the endpoints to `docs/api-reference.md`; verify against the code
