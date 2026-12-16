# Tasks

## 1. Start-up order and failure

- [x] 1.1 In `TenantProvisioningService.migrateAllTenants`, collect failed schema names and throw one `IllegalStateException` listing them after the loop; verify with a unit test using a mocked `migrateTenant` failure for one of three schemas (all three attempted, one exception naming the one)
- [x] 1.2 Change `TenantMigrationStartupRunner` to `SmartInitializingSingleton`, delete its try/catch and `@Order`, and correct its class comment; verify the start-up log shows tenant migrations completing before "Tomcat started on port"

## 2. Integration test

- [x] 2.1 Add an integration test (same PostgreSQL setup as `contextLoads`) that provisions a fresh schema and checks `flyway_schema_history` reaches the highest version in `db/migration/tenants`; verify it passes
- [x] 2.2 Add a test that a failing tenant migration (a test-only migration location with a broken script) leaves the schema at its previous version and makes `migrateAllTenants` throw; verify it passes and the schema is unchanged

## 3. Docs

- [x] 3.1 Describe the start-up order and the stop-on-failure rule in `docs/high-level-architecture.md`, and add "tenant migrations must be transactional" to `docs/database-schema.md`; verify against the code
