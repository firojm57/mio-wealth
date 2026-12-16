# Tasks

## 1. Health

- [x] 1.1 Add `spring-boot-starter-actuator`; configure health-only exposure, probes and `show-details: never`; verify 200 UP, 503 readiness with the database stopped, 404 for `/actuator/env`
- [x] 1.2 Add `HEALTHCHECK` (readiness, 60 s start period) to the `Dockerfile`; verify `docker compose ps` shows healthy (and unhealthy with the database stopped)

## 2. Request IDs

- [x] 2.1 Add `RequestIdFilter` (accept well-formed header or generate, MDC, response header, clear in `finally`); verify a filter test for both cases and a malformed header
- [x] 2.2 Add `%X{requestId:-}` to both patterns in `logback-spring.xml`; verify a log line shows the ID
- [x] 2.3 Add `requestId` to `ErrorResponseVO` and fill it in `GlobalExceptionHandler`; show "Reference: <id>" in the UI's 500 toast; verify MockMvc and interceptor tests

## 3. Log hygiene

- [x] 3.1 Remove amounts, names and e-mails from INFO/WARN log statements in `InvestmentController`, `BalanceController`, `InvestmentServiceImpl`, `LiabilityServiceImpl`, `TenantProvisioningService` and any other match of `grep -rn "log\.\(info\|warn\)" | grep -i "amount\|price\|email\|name"`; verify the grep is clean

## 4. Docs

- [x] 4.1 Document health endpoints, request IDs and the logging rule in `docs/high-level-architecture.md`, and the `requestId` field in `docs/low-level-design.md`; verify against the code
