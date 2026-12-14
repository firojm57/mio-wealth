# Tasks

## 1. Server

- [ ] 1.1 Set the session cookie in `AuthController.login` with `ResponseCookie` and a `Secure` property (false only in the local profile); remove `token`/`tokenType` from `AuthResponseVO`; verify a MockMvc test for the cookie attributes and the body
- [ ] 1.2 Read the token from the cookie in `JwtAuthenticationFilter` and delete the header branch; verify `JwtAuthenticationFilterTest` covers cookie accepted and header ignored
- [ ] 1.3 Add `POST /api/v1/auth/logout` (204, cookie cleared, permitted without a session); verify a MockMvc test
- [ ] 1.4 Enable CSRF with the SPA configuration in `SecurityConfiguration`; verify a POST without the token gets 403 and with it succeeds, and that a fresh browser gets the `XSRF-TOKEN` cookie from its first GET (even a 401) so sign-in works without a reload

## 2. UI

- [ ] 2.1 Delete `auth.interceptor.ts`, its registration and the token and profile storage code in `AuthService`; keep `currentUser` in memory with `isAuthenticated` computed from it; verify `grep -rn "localStorage\|sessionStorage" imui/src/app` finds nothing auth-related
- [ ] 2.2 Add `restoreSession()` via `provideAppInitializer` using `GET /api/v1/users/profile`; make `logout()` call the logout endpoint; verify unit tests for 200 and 401 and a manual reload while signed in
- [ ] 2.3 Check sign-up, sign-in, every add/edit/delete and sign-out in the browser; verify no 403 and no token in storage or readable cookies

## 3. Docs

- [ ] 3.1 Update `docs/security-architecture.md` (cookie session, CSRF, logout) and `docs/low-level-design.md` (auth endpoints, using curl with a cookie jar); verify against the code
