# Proposal

## Why

The repository is public, and the JWT signing secret and database password have defaults written into `application.yml`, `JwtTokenProvider` and `docker-compose.yml`. Any deployment that forgets to set them signs tokens with a secret anyone can read, so a stranger could forge a session for any known user ID. This has to be closed before the first real customer signs up.

The same config lets Hibernate alter the schema (`ddl-auto: update` in compose) behind Flyway's back and silently "repairs" changed tenant migrations, so the database can drift from what the migrations describe.

## What Changes

- **BREAKING**: Remove every built-in default for `JWT_SECRET` and the database password. The app refuses to start when either is missing. Existing sessions signed with the old default stop working once a new secret is set.
- **BREAKING**: `docker compose up` fails fast with a clear message when `JWT_SECRET` or `POSTGRES_PASSWORD` is not set; `.env.example` ships with these values empty instead of placeholder text that would pass as a real secret.
- Add an opt-in `local` Spring profile that holds the developer defaults, so local runs stay one command and production never picks them up by accident.
- Flyway alone owns the schema: Hibernate `ddl-auto` is fixed to `none` and no longer overridable from the environment; compose stops setting it to `update`.
- Flyway validates applied migrations on every run (shared and tenant), and the automatic `flyway.repair()` before tenant migrations is removed.
- Until the first release, schema changes edit the existing `V1` shared and tenant scripts directly; after it, each change is a new versioned migration. Developers recreate their local database after pulling a `V1` change.
- Application log level defaults to `INFO`; `DEBUG` becomes opt-in through `LOG_LEVEL`.
- Remove the unused single-argument `JwtTokenProvider.generateToken(String)`.

## Capabilities

### New Capabilities
- `runtime-configuration`: how the server obtains secrets and environment settings at startup, which settings are mandatory, and how the schema and log level are controlled in a deployed environment.

### Modified Capabilities
<!-- None: no specs exist yet. -->

## Impact

- Code: `server/src/main/resources/application.yml`, new `application-local.yml`, `JwtTokenProvider`, `TenantProvisioningService`.
- Deployment: `docker-compose.yml`, `.env.example`, `run.bat`, README running modes.
- Docs: `docs/security-architecture.md`, `docs/database-schema.md` (stale `ddl-auto: validate` note).
- Operations: every existing environment must set a fresh random `JWT_SECRET` and a real database password before upgrading; all users are signed out once.
- No API or database schema changes.

## Out of scope

- Auth hardening (password policy, rate limits, token lifetime, logout, Swagger exposure, error message leakage): `harden-auth`.
- Failing startup when a tenant migration fails (today it is logged and ignored): `safe-tenant-migrations`.
- Secret managers or vaults: environment variables from the hosting platform are enough for launch.
- Making the repository private or rewriting git history: the old default stays in history, so it is treated as burned rather than hidden.
