# Proposal

## Why

Sign-up and sign-in protect every user's financial data, and today they are weak (audit 2.1, 6.2):

- The backend accepts the password "1" and the user ID "a". Only the UI asks for 6 characters, and any API client skips it.
- Nothing limits how many passwords someone may try, so a user ID can be guessed against for ever.
- Registration saves the login row, then creates the tenant schema, then the profile. If a later step fails, a half-made account remains that can log in to a broken schema, and the user ID is taken.
- Two sign-ups with the same ID in different letter case ("Firoj", "firoj") create two accounts.
- Swagger UI and the OpenAPI document are public in every environment, publishing the whole API surface.

## What Changes

- **Password rule in the backend:** 8 to 72 characters (bcrypt reads only the first 72 bytes) and not the same as the user ID. The UI shows the same rule.
- **User ID rule:** 4 to 30 characters of letters, digits, dot, underscore or hyphen. IDs are unique regardless of letter case, and sign-in ignores case. Existing accounts keep working.
- **Sign-in limits:** after 5 failed sign-ins for one user ID within 15 minutes, that ID is locked for 15 minutes; one IP address may make at most 20 sign-in and 5 sign-up attempts per 15 minutes. A blocked attempt gets 429 with a `Retry-After` header and a plain message. The failure message never says whether the user ID exists.
- **Atomic registration:** create the schema and the profile first, save the login row last. On any failure, drop the new schema and return an error, so no half-made account remains. A clash on the same user ID returns 409.
- **API docs off by default:** Swagger UI and `/v3/api-docs` are disabled unless `API_DOCS_ENABLED=true`. The `local` profile turns them on.

## Capabilities

### New Capabilities
- `user-auth`: rules for creating an account and signing in, and the limits that protect accounts.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: shared `V1` script (unique index on `lower(user_id)`), `UserRegisterVO`, `AuthServiceImpl`, `UserRepository` (case-insensitive lookups), `TenantProvisioningService` (drop schema on failure), new `LoginAttemptLimiter`, `AuthController` (429), `application.yml` and `application-local.yml` (`springdoc` switches).
- UI: sign-up form rules and messages; login shows the 429 message.
- Docs: `docs/security-architecture.md` (password policy, rate limits, Swagger access).
- Depends on `harden-secrets-and-config` (PR #66) for the `local` profile.

## Out of scope

- Forgot password: `add-account-recovery`.
- Two-factor sign-in, social login.
- Moving the token from `localStorage` to a cookie: `move-token-to-httponly-cookie`.
- A shared rate-limit store (Redis): launch runs one server instance; revisit when scaling out.
