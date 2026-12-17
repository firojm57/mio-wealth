# Security, Authentication & Multi-Tenant Session Architecture

This document provides a comprehensive specification of the security architecture implemented in **Mio Wealth**, covering Spring Security 7, JWT token mechanics with embedded tenant claims, password hashing, stateless sessions, and frontend session recovery.

---

## 1. Spring Security 7 Stateless Filter Chain with Multi-Tenancy

Mio Wealth uses Spring Security 7 configured with **stateless session creation** (`SessionCreationPolicy.STATELESS`). The server does not maintain server-side HTTP sessions (`HttpSession`) in memory; all authentication state and tenant routing coordinates are carried within signed JSON Web Tokens (JWT).

```mermaid
graph TD
    ClientReq["Incoming HTTP Request"] --> CorsF["1. CorsFilter<br/>(Allowed Origins, Methods, Headers)"]
    CorsF --> CsrfF["2. CsrfFilter<br/>Changes need X-XSRF-TOKEN matching the XSRF-TOKEN cookie (else 403)"]
    CsrfF --> JwtF["3. JwtAuthenticationFilter<br/>Reads the JWT from the HttpOnly mio_session cookie"]

    JwtF --> TokenCheck{Valid & Non-Expired JWT?}

    TokenCheck -->|Yes| SetTenant["TenantContext.setTenantId(tenantClaim)<br/>Extracts 'tenant' claim from JWT"]
    SetTenant --> SetContext["SecurityContextHolder.setAuthentication()<br/>Principal: username, Role: ROLE_USER"]
    TokenCheck -->|No / Missing| NoAuth["TenantContext remains 'public'<br/>SecurityContextHolder remains anonymous"]

    SetContext --> AuthFilter["4. AuthorizationFilter<br/>Inspects SecurityContext vs Endpoint Rules"]
    NoAuth --> AuthFilter

    AuthFilter --> MatchRules{Endpoint Rule}

    MatchRules -->|PermitAll| Dispatch["Forward to Controller / DispatcherServlet"]
    MatchRules -->|Authenticated & Principal Present| Dispatch
    MatchRules -->|Authenticated & Anonymous| Reject401["HTTP 401 Unauthorized Response"]

    Dispatch --> ControllerResponse["Controller Execution & Database Query"]
    ControllerResponse --> FinallyClear["finally { TenantContext.clear(); }<br/>Prevents ThreadLocal Leaks"]
```

---

## 2. JWT (JSON Web Token) Lifecycle & Specification

* **Implementation**: [`JwtTokenProvider.java`](../server/src/main/java/com/greenboard/investman/security/JwtTokenProvider.java)
* **Cryptographic Algorithm**: **HMAC-SHA256** using an externalized 256-bit secret key.
* **Secret**: mandatory, supplied only by the environment (`JWT_SECRET`), at least 32 bytes. There is no built-in default: without it the server refuses to start, and a shorter key fails startup with `WeakKeyException`. Generate one with `openssl rand -base64 48`. The `local` profile carries a development-only secret for running on a laptop. Changing the secret signs every user out once.
* **Token Structure**:
  * **Header**: `{"alg": "HS256", "typ": "JWT"}`
  * **Payload Claims**:
    * `sub` (Subject): The unique `username`
    * `tenant`: The assigned PostgreSQL schema name (e.g., `tenant_a1b2c3d4...`)
    * `iat` (Issued At): Timestamp of issuance
    * `exp` (Expiration): Issued timestamp + expiration window (Default: 24 hours / `86,400,000 ms`)
  * **Signature**: `HMACSHA256(base64UrlEncode(header) + "." + base64UrlEncode(payload), secret)`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Client (Angular)
    participant AuthCtrl as AuthController
    participant AuthSvc as AuthServiceImpl
    participant JwtProvider as JwtTokenProvider
    participant ProtectedCtrl as Protected Controller (e.g. InvestmentController)
    participant Filter as JwtAuthenticationFilter
    participant TenantCtx as TenantContext

    Note over Client,TenantCtx: Phase 1: Authentication & Token Issuance
    Client->>AuthCtrl: POST /api/v1/auth/login { username, password }
    AuthCtrl->>AuthSvc: login(request)
    AuthSvc->>AuthSvc: Verify BCrypt password against user_login
    AuthSvc->>JwtProvider: generateToken(username, user.getTenantSchema())
    JwtProvider-->>AuthSvc: Signed JWT string with 'tenant' claim
    AuthSvc-->>AuthCtrl: AuthResponseVO(token, username, profile)
    AuthCtrl-->>Client: HTTP 200 OK { userId, userProfile }<br/>Set-Cookie: mio_session=<JWT>; HttpOnly; Secure; SameSite=Strict; Path=/api
    Client->>Client: Keeps only the profile, in memory

    Note over Client,TenantCtx: Phase 2: Authenticated Multi-Tenant Request
    Client->>Filter: GET /api/v1/investments<br/>Cookie: mio_session=<JWT> (sent by the browser)
    Filter->>JwtProvider: validateToken(token)
    JwtProvider-->>Filter: true
    Filter->>JwtProvider: getTenantFromToken(token)
    JwtProvider-->>Filter: "tenant_12345"
    Filter->>TenantCtx: setTenantId("tenant_12345")
    Filter->>ProtectedCtrl: Proceeds chain with Authenticated Principal
    ProtectedCtrl-->>Client: HTTP 200 OK (Isolated tenant data)
    Filter->>TenantCtx: clear() [In finally block]
```

---

## 3. Endpoint Access Control Matrix

Declared inside [`SecurityConfiguration.java`](../server/src/main/java/com/greenboard/investman/SecurityConfiguration.java):

| Route / URI Pattern | HTTP Methods | Access Level | Description |
| :--- | :--- | :--- | :--- |
| `/api/v1/auth/**` | `POST` | `permitAll()` | Public self-registration (`/register`), sign in (`/login`), sign out (`/logout`) and password reset (`/forgot-password`, `/reset-password`). |
| `/api/v1/users/profile` | `GET` | `permitAll()` | "Who is signed in?" asked on start: the profile, or 204 when nobody is. |
| `/api/**` | Any | `authenticated()` | Every other API call needs a valid session cookie. User data lives only under `/api`. |
| Any other request | `GET` | `permitAll()` | The app shell (`index.html` for paths of up to three segments with no file extension), static files and `robots.txt`. None of these carry user data. |
| `/v3/api-docs`, `/swagger-ui.html` | `GET` | off by default | Served only when `API_DOCS_ENABLED=true`; the `local` profile turns them on. Otherwise they answer 404. Keep them off in production. |

---

## 4. Password Encryption Architecture

Passwords stored in `public.user_login.password` are protected using **BCrypt** with an adaptive work factor (cost 10).
* During registration (`/api/v1/auth/register`), raw passwords are encrypted with `passwordEncoder.encode(request.getPassword())` before persistence in `public.user_login`.
* Authentication employs constant-time hash verification via `passwordEncoder.matches(raw, hash)`.

### Account rules (checked by the server for every client; the sign-up form shows the same rules)
* **E-mail:** stored in `user_login` and unique whatever the letter case (unique index on `lower(email)`); a used e-mail answers **409**.
* **User ID:** 4 to 30 letters, digits, dots, underscores or hyphens. Stored as typed, but unique whatever the letter case (a unique index on `lower(user_id)` in the shared `V1` script), and sign-in ignores case. A taken ID answers **409**.
* **Password:** 8 to 72 characters (BCrypt reads only the first 72 bytes) and not the same as the user ID, ignoring case. Passwords are never trimmed.
* **Failure message:** a wrong password and an unknown user ID both answer 401 `"Invalid user ID or password."`.

### Attempt limits (`LoginAttemptLimiter`)
| Key | Limit | Counts |
| :--- | :--- | :--- |
| One user ID (case ignored) | 5 per 15 minutes | failed sign-ins; cleared by a successful one |
| One IP address, sign-in | 20 per 15 minutes | every attempt |
| One IP address, sign-up | 5 per 15 minutes | every attempt |
| One IP address, reset request | 10 per hour | every attempt |
| One e-mail, reset request | 3 per hour | every attempt; past the limit the request still answers 202 but sends nothing |

Once a key reaches its limit it is blocked for one window from the last attempt; a blocked request answers **429** with `Retry-After` (seconds) and `"Too many attempts. Please try again in N minutes."`, even when the password is right. Counters live in memory, per server instance, and reset on restart; that is enough while one instance runs. Behind Caddy the client IP comes from the forwarded headers (`server.request.header.forwarded.strategy: framework`); Caddy replaces any `X-Forwarded-For` a client sends, and the app port is never published in production, so the IP cannot be faked (see the [deployment guide](deployment.md)).

### All-or-nothing registration
`register` creates the tenant schema, runs its migrations and seeds the profile first, and saves the `user_login` row last. If any step fails it drops the new schema (`TenantProvisioningService.dropTenant`) and returns the error, so no half-made account remains and the same user ID can sign up again.

### Password reset (`PasswordResetService`)
* `POST /api/v1/auth/forgot-password` always answers **202** with no body, so nobody can learn which e-mails have accounts. For a known e-mail the server makes 32 random bytes, stores only their SHA-256 in `user_login.reset_token_hash` with a 30-minute expiry, and e-mails `APP_BASE_URL/reset-password?token=<secret>`. A new request replaces the previous link, so each account has at most one open link.
* `POST /api/v1/auth/reset-password` checks the hash and expiry, applies the sign-up password rules, saves the new hash, clears the link, sets `password_changed_at` and clears the user's failed sign-in count, in one transaction; any bad or used link answers **400** `"This link is invalid or has expired."`. The user then gets a "password was changed" e-mail.
* `JwtAuthenticationFilter` refuses a token whose `iat` is before `password_changed_at` (401 `"Your password was changed. Please sign in again."`), so every other device is signed out.
* Mail goes through `JavaMailSender` over SMTP (`SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `MAIL_FROM`, `APP_BASE_URL`), sent in the background so the answer takes the same time either way. Without them the server logs `password reset e-mail not sent: mail is not configured`. The link itself is logged only when `app.mail.log-reset-links` is true, which only the `local` profile sets.

---

## 5. Cross-Origin Resource Sharing (CORS) & CSRF Policy

### CORS Configuration:
Externalized via the `CORS_ALLOWED_ORIGINS` environment variable (default: `http://localhost:8080,http://localhost:4200`):
* **Allowed Methods**: `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS`, `PATCH`
* **Allowed Headers**: `*` (including `Content-Type` and `X-XSRF-TOKEN`)
* **Credentials Allowed**: `true`
* **Preflight Max Age**: `3600` seconds (1 hour browser cache for preflight checks)

### Session cookie
* Sign-in answers `{ userId, userProfile }` and sets the JWT as `mio_session`: `HttpOnly` (page scripts cannot read it), `Secure` (HTTPS only; off only in the `local` profile, `app.session-cookie.secure`), `SameSite=Strict` (never sent from another site), `Path=/api`, `Max-Age` equal to the token lifetime (24 hours). The token is never in the response body or in browser storage.
* `JwtAuthenticationFilter` reads only this cookie; an `Authorization` header is ignored. Auth endpoints (`/api/v1/auth/**`) ignore the cookie, so a stale one never blocks signing in, signing out or resetting a password.
* `POST /api/v1/auth/logout` answers **204** and clears the cookie (`Max-Age=0`), with or without a valid session.

### CSRF Strategy:
Because the browser sends the session cookie on its own, CSRF protection is on (`csrf(c -> c.spa())`). The server sets a readable `XSRF-TOKEN` cookie on every response (even a 401), and every `POST`, `PUT`, `PATCH` or `DELETE` must send the same value as `X-XSRF-TOKEN`, or it gets **403**. Angular's `HttpClient` does this by itself for same-origin requests. `SameSite=Strict` on the session cookie is the first layer; the token is the second.

### Response headers
* **HTTPS and HSTS:** in production Caddy serves HTTPS only and redirects HTTP. Spring Security sends `Strict-Transport-Security` on requests it sees as HTTPS, which behind Caddy is every request.
* **Content-Security-Policy:** every response carries `default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'`. Scripts load only from the app's own origin, so an injected inline script does not run; styles allow inline because Angular component styles are inline.

---

## 6. Client-Side Session: Start, Expiry and Sign-out

The page cannot read the session cookie, so `AuthService` keeps only who is signed in, in memory (`currentUser`; `isAuthenticated` is computed from it). Nothing about the session is in `localStorage` or `sessionStorage`.

* **Start and reload:** an app initializer calls `GET /api/v1/users/profile` before the first route. **200** restores the user; **204** (nobody signed in; this one `GET` is open to all) or **401** leaves the app signed out with no message. The same request gives a fresh browser its `XSRF-TOKEN` cookie.
* **Expiry while open:** when the session ends (24 hours, password changed elsewhere), the next API call answers **401**, and `errorInterceptor` signs the user out with a message and sends them to `/login`. A 401 while already signed out says nothing.
* **Sign-out:** `AuthService.logout()` calls `POST /api/v1/auth/logout` so the server clears the cookie, then clears the user and goes to `/login`.

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant AngularApp as Angular SPA
    participant Server as Spring Boot API
    participant ErrorInterceptor as errorInterceptor
    participant AuthService as AuthService

    User->>AngularApp: Opens or reloads the app
    AngularApp->>Server: GET /api/v1/users/profile (cookie sent by the browser)
    Server-->>AngularApp: 200 profile (signed in) or 204 (signed out, no message)
    User->>AngularApp: Opens a page after the session ended
    AngularApp->>Server: GET /api/v1/investments
    Server-->>ErrorInterceptor: HTTP 401
    ErrorInterceptor->>AuthService: logout("Your session has ended...")
    AuthService->>Server: POST /api/v1/auth/logout (clears the cookie)
    AuthService->>AngularApp: Clears the user, goes to /login, shows the message
```

---

## 7. Personal Data and Consent

The privacy notice (`/privacy`) and terms of use (`/terms`) are public Angular pages under [`imui/src/app/components/legal/`](../imui/src/app/components/legal/). What they promise, and where the code keeps it:

| Data | Where it lives | Kept for |
| :--- | :--- | :--- |
| User ID, password hash (BCrypt), e-mail, consent time and version | shared `user_login` | while the account exists |
| Name, e-mail, mobile | the user's schema, `user_profile` | while the account exists |
| Investments, savings, debts, cash-flow entries with tax details, categories | the user's schema | while the account exists |
| IP address | memory only (`LoginAttemptLimiter`, reset limiter) | minutes; never stored |
| Request and error logs | `logs/` (`logback-spring.xml`, `maxHistory` 30) | 30 days |
| Database backups | `backups/` and the off-host bucket (`docs/deployment.md` section 4) | 14 days |

**Consent at sign-up:** `UserRegisterVO.consent` must be `true` (`@AssertTrue`), so a registration without it answers 400 before anything is created. `AuthServiceImpl.register` stores `user_login.consented_at` (the sign-up time) and `user_login.consent_version` (`app.legal.version`). The pages show the same version from `LEGAL_VERSION` in `legal.ts`; `AuthIntegrationTest` fails if the two differ. Change both, in one pull request, whenever either text changes.

**Cookies:** only `mio_session` and `XSRF-TOKEN`, both strictly necessary (section 5), so there is no cookie banner.
