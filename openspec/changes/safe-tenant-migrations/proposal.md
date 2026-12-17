# Proposal

## Why

Every user has their own database schema, and tenant migrations run against each schema at start-up. Today a failure there is swallowed twice: `migrateAllTenants` logs and continues to the next schema, and `TenantMigrationStartupRunner` logs and continues again. The app then starts and serves that user with tables that no longer match the code, which shows up as random 500s or, worse, wrong numbers. It also runs as an `ApplicationRunner`, which Spring Boot calls after the web server has opened its port, so requests can arrive while schemas are still half migrated (its own comment says the opposite). With real users, a release that breaks one schema must stop, not start.

## What Changes

- Tenant migrations run before the web server opens its port, so no request can reach a schema that is being migrated.
- If any tenant schema fails to migrate, start-up fails after all schemas have been tried, naming every failed schema in one error. The previous release (or the container's restart policy) keeps the decision with the operator rather than silently serving broken data.
- Each tenant migration stays transactional (Flyway's default on PostgreSQL), so a failed script leaves that schema at its previous version.
- An integration test migrates a fresh tenant schema to the latest version and checks that a failing migration stops start-up.

## Capabilities

### New Capabilities
- `tenant-migrations`: when and how per-user schemas are brought to the current version, and what happens when that fails.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `TenantMigrationStartupRunner` (runs during context start-up instead of as an `ApplicationRunner`, no catch), `TenantProvisioningService.migrateAllTenants` (collects failures, throws once).
- Tests: new tenant migration integration test (needs PostgreSQL, as `contextLoads` already does).
- Docs: `docs/database-schema.md` (tenant migration behaviour), `docs/high-level-architecture.md` (start-up order).
- Depends on `harden-secrets-and-config` (PR #66), which removes `flyway.repair()` so a changed migration is reported instead of hidden.

## Out of scope

- Keeping the app up for healthy users while one schema is broken (per-tenant quarantine): more code than the launch needs; revisit when the user count makes a full stop costly.
- Running migrations in parallel or as a separate job: start-up time is fine at launch scale; see the design's risks.
- Backups before a release: part of `setup-production-deployment`.
