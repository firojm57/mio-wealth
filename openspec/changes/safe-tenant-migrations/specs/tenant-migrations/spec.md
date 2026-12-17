# Spec Delta

## Purpose

Defines when each user's database schema is brought to the current version, and what the app does when that fails, so no user is ever served from a schema that does not match the code.

## ADDED Requirements

### Requirement: Tenant schemas are current before traffic
The server SHALL apply all pending tenant migrations to every registered tenant schema before the web server accepts connections.

#### Scenario: Release with a new tenant migration
- **WHEN** the app starts with a tenant migration that existing schemas have not run
- **THEN** every tenant schema is migrated before the log line that the web server has started
- **AND** no HTTP request is answered before that

### Requirement: Failed tenant migration stops start-up
If any tenant schema fails to migrate, the server SHALL try the remaining schemas, then fail start-up with one error that names every failed schema. A failed migration SHALL leave that schema at its previous version.

#### Scenario: One schema fails
- **WHEN** a tenant migration fails for one schema out of three
- **THEN** the other two schemas are migrated
- **AND** start-up fails with an error naming the failed schema, and the process exits with a non-zero code
- **AND** the failed schema's tables and `flyway_schema_history` are as they were before the release

#### Scenario: All schemas succeed
- **WHEN** every tenant schema migrates
- **THEN** the app starts normally

### Requirement: New user schema is current
A schema created at sign-up SHALL be migrated to the latest tenant version before the account can be used.

#### Scenario: Sign-up after a release
- **WHEN** a user signs up on a release with new tenant migrations
- **THEN** their schema's `flyway_schema_history` shows the latest tenant version
