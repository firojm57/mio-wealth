# Design

## Context

Secrets and database settings come from `application.yml` placeholders, each with a hard-coded fallback (`${JWT_SECRET:9a4f…}`, `${SPRING_DATASOURCE_PASSWORD:root}`). `JwtTokenProvider` repeats the same secret in its `@Value` default, and `docker-compose.yml` repeats it again along with `SPRING_JPA_HIBERNATE_DDL_AUTO: update`. Tenant schemas are migrated by `TenantProvisioningService`, which calls `flyway.repair()` before every `migrate()`. See proposal.md for why this matters.

Spring Boot binds environment variables with higher precedence than `application.yml`, so removing a placeholder alone does not stop an environment variable from overriding a setting.

## Goals / Non-Goals

**Goals:**
- Missing or weak secrets stop the app at startup, never at the first request.
- Local development stays a single command.
- Smallest diff: no new classes, no new dependencies.

**Non-Goals:**
- A custom configuration validator, secret manager or `@ConfigurationProperties` refactor.
- Changing how tenant migration failures are handled at startup (`safe-tenant-migrations`).

## Decisions

### 1. Remove the defaults and let existing checks fail startup
Reused: Spring's placeholder resolution and jjwt's key check. `app.jwt.secret: ${JWT_SECRET}` and `password: ${SPRING_DATASOURCE_PASSWORD}` have no fallback, so a missing value fails context startup with "Could not resolve placeholder 'JWT_SECRET'". `Keys.hmacShaKeyFor` already throws `WeakKeyException` for keys under 256 bits, which also covers an empty value. `JwtTokenProvider` reads `${app.jwt.secret}` with no default of its own. Boot's property binder, unlike `@Value`, passes an unresolved placeholder on as a literal, so the database password would only fail later as a Postgres login error. `main` therefore reads `spring.datasource.password` as a required property when the environment is ready (one listener, no new class), which fails with the same "Could not resolve placeholder 'SPRING_DATASOURCE_PASSWORD'" message.
*Alternative:* a startup validator bean with custom messages. Rejected: two existing checks already give clear errors.

### 2. Developer defaults live in an opt-in `local` profile
New file `application-local.yml` (configuration, not code) holds the local database login, a clearly labelled development-only secret (a new value, not the burned one) and `LOG_LEVEL: DEBUG`. Developers run `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`; `run.bat` sets `SPRING_PROFILES_ACTIVE=local`. The Dockerfile and compose never activate it.
*Alternative:* load a `.env` file through `spring.config.import`. Rejected: Spring does not parse `.env` syntax reliably, and it would add a second way to configure the app.

### 3. Compose uses required-variable syntax
`${JWT_SECRET:?JWT_SECRET is required}` and `${POSTGRES_PASSWORD:?POSTGRES_PASSWORD is required}` make `docker compose up` refuse to start when a value is unset or empty. `.env.example` leaves both empty, with a one-line hint (`openssl rand -base64 48`), so copying it verbatim cannot produce a working but public secret. The `SPRING_JPA_HIBERNATE_DDL_AUTO` line is deleted.

### 4. Force `hbm2ddl.auto=none` in the existing Hibernate customizer
Extended: `SchemaMultiTenantConnectionProvider` already implements `HibernatePropertiesCustomizer`. Its `customize()` also puts `AvailableSettings.HBM2DDL_AUTO = "none"`. Customizers run after Spring maps `spring.jpa.*`, so no environment variable can turn on runtime DDL. The `ddl-auto` placeholder is removed from `application.yml`.
*Alternative:* only hard-code `ddl-auto: none` in YAML. Rejected: an environment variable would still override it.

### 5. Validate migrations, stop auto-repair
Shared schema: delete the `validate-on-migrate` override so Flyway's default (`true`) applies. Tenant schemas: delete `flyway.repair()`; `FluentConfiguration` validates on migrate by default.

### 6. Until the first release, schema changes edit `V1`
Decided by Firoj on Dec 14: nothing is released yet, so every change that alters the schema before launch edits the `CREATE` statements in `db/migration/shared/V1__init_shared_schema.sql` or `db/migration/tenants/V1__init_tenant_tables.sql` directly, instead of adding `V2`, `V3` with `ALTER` statements. After the first release, `V1` is frozen and every schema change is a new versioned migration. Validation (decision 5) is what enforces the freeze.

Consequence: editing `V1` changes its checksum, so a developer database created from the old `V1` fails validation on the next start. The fix is to recreate the local database (`docker compose down -v`, or drop and recreate it for `run.sh`); no tooling is added for it.

### 7. Logging defaults to INFO
`com.greenboard.investman: ${LOG_LEVEL:INFO}` in `application.yml`, and the matching `defaultValue` in `logback-spring.xml` changes from `DEBUG` to `INFO`.

## Risks / Trade-offs

- [Existing environments have no `JWT_SECRET` or DB password set] → They fail to start after upgrading. That is intended; the release notes and README say what to set.
- [A tenant or shared migration was edited after being applied, which `repair()` was hiding] → Validation now fails that schema. Mitigation: run the new build against a copy of production first; review any mismatch and repair deliberately, once, by hand.
- [A developer pulls a change that edited `V1`] → Their local database fails validation at start-up. Expected before launch (decision 6); the README says to recreate the local database.
- [Someone activates the `local` profile in production] → The development secret is public. Mitigation: the profile name and file header say local only; deployment files never set it.
- [All users are signed out when the secret changes] → Acceptable before launch; no real customers yet.

## Migration Plan

1. Generate a secret (`openssl rand -base64 48`) and a strong database password; set them in the host's environment or `.env`.
2. Run the new build against a copy of the database and confirm shared and tenant migrations validate.
3. Deploy. Users sign in again once.
4. Rollback: redeploy the previous image with the same environment values; nothing in the database changes.
