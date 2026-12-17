# Design

## Context

`AuthServiceImpl.login` returns `AuthResponseVO` (`token`, `tokenType`, `userId`, `userProfile`). `JwtAuthenticationFilter` reads `Authorization: Bearer`, validates the JWT and loads the user. The UI's `AuthService` stores the token and profile in web storage, `authInterceptor` adds the header to `/api` calls, `authGuard` checks `isAuthenticated()`, and `errorInterceptor` calls `logout()` on 401. `GET /api/v1/users/profile` returns the signed-in user's profile. The UI and API are served from the same origin, so cookies flow without CORS credentials.

## Goals / Non-Goals

**Goals:** no token reachable from page scripts; sign-out that really ends the browser session; protection from cross-site requests; less UI code than today.

**Non-Goals:** refresh tokens, server-side session storage.

## Decisions

1. **Keep the JWT, change only its transport.** The token, its signing and `add-account-recovery`'s `iat` check stay. The cookie is built with Spring's `ResponseCookie` (name `mio_session`, `HttpOnly`, `SameSite=Strict`, `Path=/api`, `Max-Age` from `jwt.expiration-ms`, `Secure` from a property that is `true` by default and `false` in the local profile for plain-HTTP development).
2. **Filter reads the cookie only.** `JwtAuthenticationFilter` takes the value with `WebUtils.getCookie(request, "mio_session")`; the header branch is deleted. `/api/v1/auth/**` ignores the cookie, so a stale one never blocks signing in again or signing out. Accepting both would keep the stolen-token risk alive for no user benefit, since the only client is the bundled UI.
3. **Logout endpoint** in `AuthController`: `POST /api/v1/auth/logout` returns 204 with the same cookie and `Max-Age=0`. It is permitted without a valid session so a half-expired browser can always clear it.
4. **CSRF on with the SPA pattern.** `SameSite=Strict` already stops other sites from sending the cookie; CSRF tokens are added as a second layer because browsers differ and the cost is one line: `csrf(c -> c.spa())` on Spring Security 7 (cookie `XSRF-TOKEN`, header `X-XSRF-TOKEN`). Angular's `HttpClient` reads that cookie and sends the header on same-origin `POST`/`PUT`/`DELETE` by default. `/api/v1/auth/login`, `register`, `forgot-password` and `reset-password` stay protected too; the UI first makes any `GET` (the session check) so the cookie exists.
5. **UI: delete instead of adapt.** Remove `authInterceptor` and its registration, `TOKEN_KEY`/`USER_KEY`, `getStoredToken`, `getStoredUser`, `persistSession`, `initializeSession` and `getToken`. `AuthService` keeps `currentUser` as a signal in memory, `isAuthenticated = computed(() => !!currentUser())`, and a `restoreSession()` that calls `GET /api/v1/users/profile` once (`provideAppInitializer`), setting `currentUser` on 200 and leaving it `null` otherwise. That one `GET` is open to all and answers 204 when nobody is signed in, so a signed-out visit logs no failed request in the browser console; `errorInterceptor` stays silent on a 401 while already signed out. `logout()` calls the logout endpoint, clears `currentUser` and navigates to `/login`. The guard keeps using `isAuthenticated()`, because the initializer finishes before routing.
6. **Profile no longer in browser storage**, which also removes the user's name and e-mail from storage that outlives the tab.

## Risks / Trade-offs

- Every user is signed out once when this ships (their stored token is ignored). Acceptable; the release notes say so.
- One extra request on app start (the profile check). It replaces reading storage and is needed anyway to show the user's name.
- Developers using tools like curl or Swagger must sign in through the login endpoint with a cookie jar. Documented in `docs/api-reference.md` (curl with a cookie jar); Swagger's "Try it out" sends the XSRF header in the local profile.
