# Spec Delta

## Purpose

Defines how Mio Wealth reports its health, how a request can be traced from a user's error to the server log, and what may appear in logs.

## ADDED Requirements

### Requirement: Health endpoint
The server SHALL answer `GET /actuator/health`, `/actuator/health/liveness` and `/actuator/health/readiness` without a sign-in, showing only the status. Readiness SHALL be DOWN when the database cannot be reached. No other Actuator endpoint SHALL be reachable over HTTP.

#### Scenario: Healthy app
- **WHEN** the app is running with its database
- **THEN** `GET /actuator/health` answers 200 with status UP and no component details (only the names of the `liveness` and `readiness` groups, which Spring always lists)

#### Scenario: Database down
- **WHEN** the database stops
- **THEN** `GET /actuator/health/readiness` answers 503 with status DOWN

#### Scenario: Other endpoints hidden
- **WHEN** someone requests `/actuator/env`
- **THEN** the answer is 404

### Requirement: Container health check
The Docker image SHALL declare a health check against readiness, so the container runtime marks an app that cannot serve as unhealthy.

#### Scenario: Compose status
- **WHEN** the stack is started with `docker compose up` and the app has started
- **THEN** `docker compose ps` shows the app as healthy

### Requirement: Every request has an ID
Each HTTP request SHALL have a request ID, taken from a well-formed incoming `X-Request-Id` header or generated. The server SHALL return it in the `X-Request-Id` response header, write it on every log line for that request, and include it as `requestId` in every API error body.

#### Scenario: User reports an error
- **WHEN** a request fails with 500
- **THEN** the error body contains a `requestId` and the server log lines for that request contain the same ID

### Requirement: Logs hold no personal financial details
Log lines at INFO level and above SHALL NOT contain amounts, asset, saving or debt names, e-mail addresses, phone numbers or names of users. They MAY contain record IDs, user IDs and tenant schema names.

#### Scenario: Create an investment
- **WHEN** a user adds an investment
- **THEN** the INFO log line names the action and the record ID but not the name or amount
