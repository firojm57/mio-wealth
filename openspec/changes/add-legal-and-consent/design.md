# Design

## Context

Sign-up posts `UserRegisterVO` (user ID, password, names, e-mail, mobile) to `/api/v1/auth/register`, which creates the `user_login` row and the user's schema. After `fix-spa-routing`, every non-API path is served the SPA without a sign-in, so new public routes need no security change. The app sets only the session and CSRF cookies after `move-token-to-httponly-cookie`, both strictly necessary.

## Goals / Non-Goals

**Goals:** a clear notice and terms, consent recorded with its version, as little code as possible.

**Non-Goals:** a consent management platform, cookie banners, re-consent flows, translations.

## Decisions

1. **Static Angular pages, not a CMS or Markdown renderer.** Two standalone components with plain HTML templates (`privacy-page`, `terms-page`), each showing its version date at the top. Changing the text is a code change reviewed in a pull request, which also gives a history of every published version. Routes use `loadComponent` like the rest of the app.
2. **One version for both texts**, `app.legal.version` (for example `2026-12-01`), shown on both pages through a constant in the UI and checked on the server. One value is enough because the two are always reviewed together.
3. **Consent as two columns on `user_login`**, added to its `CREATE TABLE` in the shared `V1` script (before the first release, schema changes edit `V1`; after it, this would be a new versioned migration): `consented_at TIMESTAMPTZ NOT NULL` and `consent_version VARCHAR(20) NOT NULL`, both set at sign-up. No new table: consent is given once at sign-up, and withdrawing it means deleting the account (`add-data-rights`).
4. **Server enforces the checkbox.** `UserRegisterVO` gains `@AssertTrue boolean consent` (a missing value reads as false) (message "consent: you must accept the terms to create an account"), so the existing validation handler from `harden-api-validation` answers 400. `AuthServiceImpl.register` stores `now()` and the configured version.
5. **No cookie banner.** Only strictly necessary cookies are used, which the notice states; a banner would add friction with nothing to choose.
6. **Not-advice note** lives once in the side menu's bottom area, visible on every signed-in page, rather than on each page.

## Risks / Trade-offs

- The texts are drafted from the product facts Firoj gave (free, India only, no advice, user-entered data), not by a lawyer. The task list makes legal review a required step before launch.
- Local databases fail Flyway validation after the `V1` edit; developers recreate them (only test accounts exist).
