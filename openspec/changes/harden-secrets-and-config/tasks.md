# Tasks

## 1. Mandatory secrets

- [ ] 1.1 In `application.yml`, remove the fallbacks from `app.jwt.secret` (`${JWT_SECRET}`) and `spring.datasource.password` (`${SPRING_DATASOURCE_PASSWORD}`); verify `./mvnw spring-boot:run` with neither set fails with "Could not resolve placeholder"
- [ ] 1.2 In `JwtTokenProvider`, read `${app.jwt.secret}` with no default and delete the unused `generateToken(String)` overload; verify `grep -rn "9a4f2c8d" server` returns nothing and the build compiles
- [ ] 1.3 Add a `JwtTokenProvider` unit test: a 31-byte secret fails construction with `WeakKeyException`, a 32-byte secret signs and validates a token; verify the test passes
- [ ] 1.4 Update `docs/security-architecture.md` (JWT section) to say the secret is mandatory, at least 32 bytes, and supplied only by the environment; verify the doc no longer implies a default exists

## 2. Opt-in local profile

- [ ] 2.1 Add `server/src/main/resources/application-local.yml` with the local DB login, a new development-only JWT secret (labelled as such, not the old value) and `LOG_LEVEL: DEBUG`; verify `./mvnw spring-boot:run -Dspring-boot.run.profiles=local` starts against a local Postgres with no env vars
- [ ] 2.2 Set `SPRING_PROFILES_ACTIVE=local` in `run.bat` and update the README local-development steps to use the profile; verify `run.bat` starts the app on a fresh shell
- [ ] 2.3 Make `InvestmentManagerApplicationTests` run with the `local` profile so it needs no secrets in the environment; verify it passes against a local Postgres

## 3. Container stack

- [ ] 3.1 In `docker-compose.yml`, use `${JWT_SECRET:?JWT_SECRET is required}` and `${POSTGRES_PASSWORD:?POSTGRES_PASSWORD is required}` for every use, and delete `SPRING_JPA_HIBERNATE_DDL_AUTO`; verify `docker compose config` fails with each message when the value is unset or empty
- [ ] 3.2 In `.env.example`, leave `JWT_SECRET` and `POSTGRES_PASSWORD` empty with a one-line hint (`openssl rand -base64 48`); verify `cp .env.example .env && docker compose config` fails until both are filled
- [ ] 3.3 Update the README production section with the two required variables and the one-time sign-out on secret change; verify the documented commands run as written

## 4. Schema owned by migrations

- [ ] 4.1 Remove the `ddl-auto` placeholder from `application.yml` and put `AvailableSettings.HBM2DDL_AUTO = "none"` in `SchemaMultiTenantConnectionProvider.customize()`; verify with a test that starting with `SPRING_JPA_HIBERNATE_DDL_AUTO=update` leaves `hibernate.hbm2ddl.auto` as `none`
- [ ] 4.2 Remove the `validate-on-migrate` override from `application.yml` so Flyway validates the shared schema by default; verify that editing an applied shared migration locally makes startup fail
- [ ] 4.3 Delete `flyway.repair()` from `TenantProvisioningService.migrateTenant`; verify with a test (or locally) that a changed applied tenant migration fails validation and leaves `flyway_schema_history` untouched
- [ ] 4.4 Fix `docs/database-schema.md` "Safety & Integrity" (it says `ddl-auto: validate`) to describe `none` plus Flyway validation; verify the doc matches the config
- [ ] 4.5 Write the schema change rule in `docs/database-schema.md` (edit `V1` until the first release, new versioned migrations after) and the "recreate your local database after a `V1` change" step in `README.md`; verify both describe the same rule

## 5. Logging

- [ ] 5.1 Default `com.greenboard.investman` to `${LOG_LEVEL:INFO}` in `application.yml` and change the matching `defaultValue` in `logback-spring.xml` to `INFO`; verify a start without `LOG_LEVEL` writes no DEBUG lines

## 6. Integration check

- [ ] 6.1 Run `./mvnw test` and `docker compose up -d --build` with a fresh `.env`; verify the app starts, a new user can register and log in, and an old token signed with the previous default is rejected with 401

## Workflow follow-up

- Before deploying anywhere that already has data, follow design.md "Migration Plan" (new secret, DB password, validate migrations against a copy).
- Archive the change after review.
