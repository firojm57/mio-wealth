# Design

## Context

`AuthServiceImpl.register` saves `User` (public `user_login`), then calls `tenantProvisioningService.provisionTenant` and `initTenantProfile`. `login` looks up the user ID exactly and throws `BadCredentialsException` with a generic message (already good). `UserRegisterVO` checks only `@NotBlank`. Springdoc is on with default paths, and `SecurityConfiguration` makes them public.

## Goals / Non-Goals

**Goals:** rules enforced on the server; guessing slowed to a crawl; no half-made accounts; API docs private in production.

**Non-Goals:** MFA, external identity providers, distributed rate limiting.

## Decisions

- **Bean Validation on `UserRegisterVO`:** `@Size(min = 8, max = 72)` on password, `@Pattern("^[A-Za-z0-9._-]{4,30}$")` on user ID, plus `@Size` on names, e-mail and mobile matching the profile columns. The "password ≠ user ID" check is one `if` in `register` (cross-field), returning 400.
- **Case-insensitive identity with derived queries:** `UserRepository.findByUserIdIgnoreCase` and `existsByUserIdIgnoreCase`, used by login and register. No data migration: existing IDs are stored as they are and still match. A unique index on `lower(user_id)` is added by a shared migration so the database also refuses a case-only duplicate; the insert's `DataIntegrityViolationException` maps to 409.
- **Order of registration steps reversed with one compensating action.** Generate the schema name, `provisionTenant`, `initTenantProfile`, then save `User`. Wrap the steps in `try`; on any exception call a new `TenantProvisioningService.dropTenant(schema)` (`DROP SCHEMA … CASCADE`, same name validation as `migrateTenant`) and rethrow. A database transaction cannot span the DDL and Flyway, so compensation is the simplest correct option.
- **`LoginAttemptLimiter`, one small in-memory class** (new code: nothing in the codebase limits requests). A `ConcurrentHashMap<String, Deque<Instant>>` keyed by `user:<id>` and `ip:<addr>`, pruned on access; methods `check(key, max, window)` and `recordFailure(key)`. `AuthServiceImpl` calls it before checking the password and clears the user key on success. The client IP comes from `request.getRemoteAddr()`; behind the reverse proxy `server.forward-headers-strategy: framework` (set in `setup-production-deployment`) makes that the real client address. Alternative considered: Bucket4j; rejected as a new dependency for two counters.
- **Springdoc switches:** `springdoc.api-docs.enabled` and `springdoc.swagger-ui.enabled` bound to `${API_DOCS_ENABLED:false}`; `application-local.yml` sets them to true. Disabled endpoints return 404 on their own, so no security rule is needed.

## Risks / Trade-offs

- [In-memory counters reset on restart and are per instance] → acceptable for one instance at launch; documented as a known limit.
- [A lockout can be triggered on purpose against someone's user ID] → it lasts only 15 minutes and does not block password recovery.
- [An existing tenant pair that differs only by case would break the new unique index] → the migration first checks for such pairs and stops with a clear error if any exist (none are expected before launch).
