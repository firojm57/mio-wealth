# Design

## Context

Spring Boot runs the shared Flyway migrations (`db/migration/shared`) during context start-up and fails start-up on error. Tenant migrations (`db/migration/tenants`) are applied by `TenantProvisioningService.migrateTenant(schema)`, which already throws `IllegalStateException` on failure. `migrateAllTenants()` loops over `UserRepository.findAllTenantSchemas()` and catches each failure; `TenantMigrationStartupRunner` (an `ApplicationRunner`, `@Order(10)`) calls it and catches again. Spring Boot starts the embedded web server in the context's lifecycle phase, before `ApplicationRunner`s, so the port is open during tenant migrations.

## Goals / Non-Goals

**Goals:** no request reaches a schema mid-migration; any failed tenant migration stops start-up with a clear message; minimal code.

**Non-Goals:** per-tenant quarantine, parallel migration, a migration CLI.

## Decisions

1. **Reuse `migrateTenant`.** It already creates the schema, migrates it and throws on failure. Its Flyway locations become a constructor value (`app.tenant-migrations.locations`, default `classpath:db/migration/tenants`) so a test can add a broken script; production never sets it.
2. **Extend `migrateAllTenants` to collect failures.** Keep the loop, but add each failed schema name to a list; after the loop, if the list is not empty, throw one `IllegalStateException("Tenant migration failed for N schema(s): a, b")`. Trying all schemas first means one start-up shows every broken schema, instead of fixing them one restart at a time. The per-schema `log.error` stays (with the stack trace, which `migrateTenant` already logs).
3. **Run before the port opens.** Change `TenantMigrationStartupRunner` from `ApplicationRunner` to `SmartInitializingSingleton`: `afterSingletonsInstantiated()` runs after all beans (data source, repositories, Spring's own Flyway) are ready and before lifecycle beans such as the web server start. Delete its try/catch and the `@Order`. An exception there fails the context, so the JVM exits non-zero and the container restarts or the deploy stops. The class name stays to keep the diff small; its comment is corrected.
4. **No readiness flag of our own.** Because migration finishes before the port opens, the health endpoint from `add-health-and-observability` never answers for a half-migrated app; nothing extra is needed there.
5. **Concurrency.** Two app instances starting together both migrate; Flyway takes a PostgreSQL advisory lock per schema history table, so one waits. No code needed.

## Risks / Trade-offs

- One broken schema stops the whole app. At launch this is the right trade (a wrong balance is worse than a short outage, and the previous image can be redeployed). Documented in out of scope as a later improvement.
- Start-up time grows with the number of users (one Flyway run per schema, a few milliseconds when nothing is pending). Revisit with a separate migration job once start-up passes about a minute; the container health check's 60 s start period from `add-health-and-observability` must be raised in the same change.
- A migration that is not transactional on PostgreSQL (for example `CREATE INDEX CONCURRENTLY`) can leave a schema half done. Rule for migration authors, added to `docs/database-schema.md`: tenant migrations must be transactional.
