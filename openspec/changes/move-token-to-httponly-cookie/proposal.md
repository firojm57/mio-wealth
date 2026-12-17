# Proposal

## Why

After sign-in, the UI keeps the 24-hour sign-in token in `localStorage` (or `sessionStorage`), together with the user's name and e-mail, and adds it to every API call. Any script that ever runs on the page, for example through a vulnerable library or injected content, can read that token and use the account from anywhere for a day. Signing out only forgets the token in the browser; a copied token keeps working. For an app that holds everything a person owns, the token should be out of reach of page scripts.

## What Changes

- **BREAKING (API):** `POST /api/v1/auth/login` sets the token in a cookie (`HttpOnly`, `Secure` outside the local profile, `SameSite=Strict`, `Path=/api`, lifetime equal to the token's) and no longer returns it in the body; the body keeps the user ID and profile.
- The server reads the token from that cookie. The `Authorization: Bearer` header is no longer accepted.
- New `POST /api/v1/auth/logout` clears the cookie.
- CSRF protection is turned on for API calls that change data, using Spring Security's single-page-app support; Angular's `HttpClient` already sends the token header, so the UI needs no code for it.
- The UI stops storing the token and the profile in browser storage: it deletes the auth interceptor and the storage code, and on start-up asks `GET /api/v1/users/profile` whether the user is signed in.

## Capabilities

### New Capabilities
- `session-cookie`: how the sign-in session is carried between browser and server, protected from page scripts and cross-site requests, and ended.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `AuthController` (cookie on login, new logout), `AuthResponseVO` (token fields removed), `JwtAuthenticationFilter` (cookie instead of header), `SecurityConfiguration` (CSRF for the SPA, logout permitted), `application.yml` (cookie `Secure` flag per profile).
- UI: `AuthService` (no storage, session check on start), `auth.interceptor.ts` deleted, `app.config.ts`, `auth.guard.ts` (waits for the session check), `error.interceptor.ts` (401 handling unchanged in effect), tests.
- Docs: `docs/security-architecture.md` (session and CSRF), `docs/low-level-design.md` (auth endpoints).
- Best after `upgrade-spring-boot` (Spring Security 7's `csrf.spa()`); works on 3.x with the documented equivalent configuration.

## Out of scope

- Refresh tokens and shorter sessions: the 24-hour lifetime stays; revisit with usage data.
- Signing out of all devices: `add-account-recovery` already invalidates tokens issued before a password change, which covers the urgent case.
- Third-party API clients: the API is only used by the bundled UI.
