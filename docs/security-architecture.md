# Security, Authentication & Multi-Tenant Session Architecture

This document provides a comprehensive specification of the security architecture implemented in **Mio Wealth**, covering Spring Security 6, JWT token mechanics with embedded tenant claims, password hashing, stateless sessions, and frontend session recovery.

---

## 1. Spring Security 6 Stateless Filter Chain with Multi-Tenancy

Mio Wealth uses Spring Security 6 configured with **stateless session creation** (`SessionCreationPolicy.STATELESS`). The server does not maintain server-side HTTP sessions (`HttpSession`) in memory; all authentication state and tenant routing coordinates are carried within signed JSON Web Tokens (JWT).

```mermaid
graph TD
    ClientReq["Incoming HTTP Request"] --> CorsF["1. CorsFilter<br/>(Allowed Origins, Methods, Headers)"]
    CorsF --> CsrfF["2. CsrfFilter (Disabled for Stateless API)"]
    CsrfF --> JwtF["3. JwtAuthenticationFilter<br/>Extracts Bearer Token from Authorization Header"]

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

* **Implementation**: [`JwtTokenProvider.java`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/security/JwtTokenProvider.java)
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
    AuthCtrl-->>Client: HTTP 200 OK + JWT Token
    Client->>Client: Stores token in browser sessionStorage

    Note over Client,TenantCtx: Phase 2: Authenticated Multi-Tenant Request
    Client->>Filter: GET /api/v1/investments<br/>Header: Authorization: Bearer <token>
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
| `/api/v1/auth/**` | `POST` | `permitAll()` | Public self-registration (`/register`), sign in (`/login`) and password reset (`/forgot-password`, `/reset-password`). |
| `/api/**` | Any | `authenticated()` | Every other API call needs a valid token. User data lives only under `/api`. |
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

Once a key reaches its limit it is blocked for one window from the last attempt; a blocked request answers **429** with `Retry-After` (seconds) and `"Too many attempts. Please try again in N minutes."`, even when the password is right. Counters live in memory, per server instance, and reset on restart; that is enough while one instance runs. Behind Caddy the client IP comes from the forwarded headers (`server.forward-headers-strategy: framework`); Caddy replaces any `X-Forwarded-For` a client sends, and the app port is never published in production, so the IP cannot be faked (see the [deployment guide](deployment.md)).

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
* **Allowed Headers**: `*` (including `Authorization`, `Content-Type`)
* **Credentials Allowed**: `true`
* **Preflight Max Age**: `3600` seconds (1 hour browser cache for preflight checks)

### CSRF Strategy:
Cross-Site Request Forgery (CSRF) protection is **explicitly disabled** (`csrf(AbstractHttpConfigurer::disable)`).
* **Rationale**: CSRF attacks rely on browser ambient credentials (automatic cookie submission). Because Mio Wealth uses stateless Bearer tokens stored in client `sessionStorage` and sent via the `Authorization` header, the browser does not transmit authentication state implicitly, making classic CSRF vectors inapplicable.

### Response headers
* **HTTPS and HSTS:** in production Caddy serves HTTPS only and redirects HTTP. Spring Security sends `Strict-Transport-Security` on requests it sees as HTTPS, which behind Caddy is every request.
* **Content-Security-Policy:** every response carries `default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'`. Scripts load only from the app's own origin, so an injected inline script does not run while the sign-in token lives in the browser; styles allow inline because Angular component styles are inline.

---

## 6. Client-Side Session Recovery & Expiration Interception

When a JWT token reaches its expiration threshold (24 hours), the client smoothly intercepts the failure and sanitizes its local storage.

```mermaid
sequenceDiagram
    autonumber
    actor User as User
    participant AngularApp as Angular SPA
    participant AuthInterceptor as authInterceptor
    participant Server as Spring Boot API
    participant ErrorInterceptor as errorInterceptor
    participant AuthService as AuthService
    participant Toast as ToastService

    User->>AngularApp: Opens dashboard tab after 24+ hours
    AngularApp->>AuthInterceptor: Dispatches GET /api/v1/investments
    AuthInterceptor->>Server: Adds Header: Authorization: Bearer <expired_token>
    Server-->>ErrorInterceptor: HTTP 401 Unauthorized (ExpiredJwtException)
    ErrorInterceptor->>AuthService: authService.logout()
    AuthService->>AuthService: sessionStorage.removeItem(TOKEN_KEY)<br/>sessionStorage.removeItem(USER_KEY)
    AuthService->>AngularApp: Redirects router to /login
    ErrorInterceptor->>Toast: showToast("Your session has expired. Please sign in again.", "danger")
    Toast-->>User: Displays red financial security alert banner
```
* **Storage Isolation**: Tokens are stored in `sessionStorage` rather than `localStorage`, preventing tokens from persisting indefinitely or leaking across disparate browser windows.
