# Proposal

## Why

Nothing tells the host whether the app is alive: `/actuator/health` returns 401 because Actuator is not included, and the Docker image has no `HEALTHCHECK` (audit 6.3), so a container stuck after a failed start looks healthy and keeps getting traffic. When a user reports "it failed", there is no way to find their request in the logs. Logs also contain users' financial details: investment and debt amounts, asset names and e-mail addresses are written at INFO on every create and sell.

## What Changes

- Add Spring Boot Actuator with only the health endpoint exposed: `GET /actuator/health` (and `/liveness`, `/readiness`) answers without a sign-in, shows status only (no details), and reports DOWN when the database is unreachable.
- The Docker image gets a `HEALTHCHECK` on readiness; `docker compose` waits for it.
- Every request gets a request ID: taken from a valid incoming `X-Request-Id` header or generated. It is returned in the `X-Request-Id` response header, written on every log line for that request, and included in API error bodies, so a user can quote it and the operator can find the log lines.
- Logs no longer contain amounts, asset or debt names, e-mails or other profile details at INFO. Record IDs remain, so events can still be traced.

## Capabilities

### New Capabilities
- `operations`: health reporting, request tracing and what may appear in logs.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `pom.xml` (`spring-boot-starter-actuator`), `application.yml` (management settings), new `RequestIdFilter`, `logback-spring.xml` (pattern), `ErrorResponseVO` (`requestId`), `GlobalExceptionHandler`, log statements in `InvestmentController`, `BalanceController`, `InvestmentServiceImpl`, `LiabilityServiceImpl`, `TenantProvisioningService`.
- Deployment: `Dockerfile` (`HEALTHCHECK`), `docker-compose.yml` (app health).
- Docs: `docs/high-level-architecture.md` (operations), `docs/low-level-design.md` (error body).

## Out of scope

- An external error-tracking or monitoring service (Sentry, Grafana): the operator can add one on top of request IDs and logs once the hosting choice is made in `setup-production-deployment`.
- Metrics and dashboards (Prometheus): later.
- Tenant migration failures marking the app unhealthy: `safe-tenant-migrations` builds on this health endpoint.
