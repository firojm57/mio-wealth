# Design

## Context

No Actuator dependency. `logback-spring.xml` defines console and rolling-file patterns without MDC fields. `ErrorResponseVO` has timestamp, status, error, message and path. After `fix-spa-routing`, every path outside `/api` is public, which includes `/actuator/health`. Spring's default web exposure for Actuator is `health` only.

## Goals / Non-Goals

**Goals:** a health check the container runtime can use; one ID that links a user's error to its log lines; no personal financial data in routine logs.

**Non-Goals:** metrics, tracing systems, external error tracking.

## Decisions

- **Reuse Actuator defaults.** Add the starter; set `management.endpoints.web.exposure.include: health`, `management.endpoint.health.probes.enabled: true` and `show-details: never`. The DataSource health indicator comes for free, but the readiness group holds only `readinessState` by default, so it gets `include: readinessState,db`. The mail indicator is turned off: a mail outage must not mark the app down. No security rule change is needed after `fix-spa-routing`; `SpaController` skips `/actuator` the way it skips `/api` and `/v3`, so a hidden endpoint answers 404 instead of the app page.
- **`HEALTHCHECK` with busybox `wget`**, already in the Alpine JRE image: `wget -qO- http://localhost:8080/actuator/health/readiness || exit 1`, with a start period long enough for Flyway (60 s). Compose gets `healthcheck`-based readiness from the image; nothing depends on the app inside compose.
- **`RequestIdFilter`, one small `OncePerRequestFilter`** (new code: nothing sets MDC today), ordered first. It accepts an incoming `X-Request-Id` only if it matches `^[A-Za-z0-9-]{8,64}$`, otherwise generates a UUID. It puts the ID in MDC as `requestId`, sets the response header and clears MDC in `finally`.
- **Extend, not replace, logging config:** add `%X{requestId:-}` to both patterns in `logback-spring.xml`.
- **Extend `ErrorResponseVO` with `requestId`**, filled from MDC in the shared `build` helper of `GlobalExceptionHandler` (introduced by `harden-api-validation`); the two hand-written 401 bodies (JWT filter, security entry point) add it too. The UI's error toast for 500 appends "Reference: <id>".
- **Log hygiene by editing the existing statements:** keep the record ID and the action, drop amounts, names and e-mails. No logging framework change.

## Risks / Trade-offs

- [Public health endpoint reveals that the app runs] → status only, no details; that is what load balancers need.
- [Clients could send misleading request IDs] → the pattern limits them, and the ID is only used for correlation.
