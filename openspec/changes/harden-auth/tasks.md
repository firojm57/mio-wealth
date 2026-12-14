# Tasks

## 1. Rules

- [ ] 1.1 Add `@Size`/`@Pattern` rules to `UserRegisterVO` and the password ≠ user ID check in `register`; verify tests for "1", "a", same-as-ID and a valid sign-up
- [ ] 1.2 Add `findByUserIdIgnoreCase`/`existsByUserIdIgnoreCase` to `UserRepository` and use them in login and register; add a shared migration with a unique index on `lower(user_id)` (stops with a clear error if case-only duplicates exist); map `DataIntegrityViolationException` on user insert to 409; verify case tests
- [ ] 1.3 Update the sign-up form: 8–72 character password, user ID pattern, matching messages; verify the form blocks "1234567" and allows "abc12345"

## 2. Limits

- [ ] 2.1 Add `LoginAttemptLimiter` (in-memory, keyed by user ID and IP) and use it in login and register; return 429 with `Retry-After`; clear the user key after a successful sign-in; verify unit tests with a fixed clock for lockout and expiry
- [ ] 2.2 Show the 429 message on the login and sign-up pages; verify manually

## 3. Atomic registration

- [ ] 3.1 Add `TenantProvisioningService.dropTenant(schema)` with the existing name check; reorder `register` to provision, init profile, then save the login, dropping the schema on any failure; verify a test where `initTenantProfile` throws leaves no login and no schema

## 4. API docs

- [ ] 4.1 Bind `springdoc.api-docs.enabled` and `springdoc.swagger-ui.enabled` to `API_DOCS_ENABLED` (default false) and enable them in `application-local.yml`; add `API_DOCS_ENABLED` to `.env.example`; verify 404 by default and 200 with the local profile

## 5. Docs

- [ ] 5.1 Document the password and user ID rules, the limits, atomic registration and Swagger access in `docs/security-architecture.md`; verify against the code
