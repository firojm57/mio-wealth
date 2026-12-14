# runtime-configuration Specification

## Purpose

Defines which settings the server must receive from its environment at startup, what it refuses to run without, and how schema changes and log verbosity are controlled in a deployed environment.

## Requirements

### Requirement: Token signing secret is mandatory
The server SHALL obtain its token signing secret only from its environment and SHALL refuse to start when no secret is provided. No signing secret SHALL be stored in the repository outside the opt-in local development profile.

#### Scenario: Secret not provided
- **WHEN** the server starts without a token signing secret in its environment
- **THEN** startup fails with an error naming the missing setting
- **AND** no request is served

#### Scenario: Secret provided
- **WHEN** the server starts with a token signing secret of at least 32 bytes
- **THEN** it starts and signs and verifies tokens with that secret

### Requirement: Token signing secret has a minimum strength
The server SHALL refuse to start when the token signing secret is shorter than 32 bytes (256 bits).

#### Scenario: Secret too short
- **WHEN** the server starts with a token signing secret of 31 bytes or fewer
- **THEN** startup fails with an error stating the secret is too weak

### Requirement: Database password is mandatory
The server SHALL obtain the database password only from its environment and SHALL refuse to start when none is provided. No database password SHALL be stored in the repository outside the opt-in local development profile.

#### Scenario: Database password not provided
- **WHEN** the server starts without a database password and without the local development profile
- **THEN** startup fails with an error naming the missing setting

### Requirement: Developer defaults are opt-in only
Development-only defaults (local database login, a development signing secret, verbose logging) SHALL apply only when the local development profile is explicitly activated, and SHALL never apply by default.

#### Scenario: Local profile active
- **WHEN** a developer starts the server with the local development profile against a local database
- **THEN** it starts without any further environment settings

#### Scenario: No profile active
- **WHEN** the server starts with no profile activated
- **THEN** none of the development defaults are used

### Requirement: Container stack refuses to start without secrets
The container stack SHALL refuse to start when the token signing secret or the database password is unset or empty, and SHALL report which setting is missing.

#### Scenario: Secret missing from the stack environment
- **WHEN** an operator starts the container stack without setting the token signing secret
- **THEN** the stack does not start and reports that the token signing secret is required

### Requirement: Schema is changed only by migrations
The server SHALL NOT create, alter or drop database objects through the ORM at runtime in any environment; only versioned migrations SHALL change the schema. This setting SHALL NOT be overridable from the environment.

#### Scenario: Environment asks the ORM to update the schema
- **WHEN** the server starts with an environment setting that asks the ORM to update the schema
- **THEN** the setting is ignored and the schema is left unchanged

### Requirement: Applied migrations are validated, never silently repaired
Before applying migrations to the shared schema or to any tenant schema, the server SHALL verify that already-applied migrations match the migration files, and SHALL NOT rewrite the migration history to make a mismatch pass.

#### Scenario: Applied shared migration was edited
- **WHEN** the server starts and an applied shared migration's content differs from its file
- **THEN** startup fails with a migration validation error

#### Scenario: Applied tenant migration was edited
- **WHEN** a tenant schema is migrated and one of its applied migrations differs from its file
- **THEN** that tenant's migration fails with a validation error
- **AND** the tenant's migration history is left unchanged

### Requirement: Schema changes before and after the first release
Until the first release, schema changes SHALL be made by editing the existing `V1` shared and tenant migration scripts. After the first release, `V1` and every applied migration SHALL stay unchanged and each schema change SHALL be a new versioned migration.

#### Scenario: Change before launch
- **WHEN** a change before the first release adds a column to a tenant table
- **THEN** the column is added to that table's `CREATE TABLE` statement in the tenant `V1` script and no new migration file is added

#### Scenario: Change after launch
- **WHEN** a change after the first release adds a column
- **THEN** it is added by a new versioned migration and `V1` is not edited

### Requirement: Production log level is INFO by default
The server's application log level SHALL default to INFO and SHALL be raised to DEBUG only when an operator sets it explicitly.

#### Scenario: No log level set
- **WHEN** the server starts without a log level setting
- **THEN** application DEBUG messages are not written to any log
