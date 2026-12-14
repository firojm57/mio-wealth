# Spec Delta

## Purpose

Defines how Mio Wealth runs in production: what is reachable from the internet, how traffic is encrypted, how users' data is backed up and restored, and how a release and a rollback are done.

## ADDED Requirements

### Requirement: HTTPS only through one proxy
In production, the only ports reachable from outside the server SHALL be 80 and 443 on the proxy. The proxy SHALL serve the app over HTTPS with a valid certificate for the configured domain and SHALL redirect HTTP to HTTPS. Responses SHALL include `Strict-Transport-Security`.

#### Scenario: Plain HTTP
- **WHEN** a browser opens `http://<domain>/login`
- **THEN** it is redirected to `https://<domain>/login`

#### Scenario: Port scan
- **WHEN** someone outside the server connects to ports 5432 or 8080
- **THEN** the connection is refused or times out

#### Scenario: HSTS
- **WHEN** a browser loads `https://<domain>/`
- **THEN** the response has a `Strict-Transport-Security` header

### Requirement: Database never published
PostgreSQL SHALL NOT be published on any network interface in production, and SHALL be published only on `127.0.0.1` in the development Compose file.

#### Scenario: Developer machine
- **WHEN** a developer runs `docker compose up`
- **THEN** PostgreSQL listens on `127.0.0.1` only

### Requirement: Real client details behind the proxy
The server SHALL use the proxy's forwarded headers to determine the request scheme and the client IP, and clients SHALL NOT be able to set the client IP the server sees.

#### Scenario: Forged header
- **WHEN** a client sends its own `X-Forwarded-For: 1.2.3.4` to the domain
- **THEN** the server sees the client's real address, not `1.2.3.4`

### Requirement: Content-Security-Policy
Every HTML response SHALL carry a Content-Security-Policy that allows scripts only from the app's own origin and forbids framing, and the app SHALL work without violating it.

#### Scenario: Normal use
- **WHEN** a user signs in and opens every page
- **THEN** the browser reports no Content-Security-Policy violations

#### Scenario: Injected script
- **WHEN** a page somehow contains an inline `<script>`
- **THEN** the browser does not run it

### Requirement: Daily off-host backups
The production database SHALL be backed up at least daily and before every release, as a full dump covering every user's schema. Backups SHALL be readable only by the operator, kept for at least 14 days, and copied off the server.

#### Scenario: Daily run
- **WHEN** a day passes
- **THEN** a new dump exists on the server and in the off-host storage

#### Scenario: Restore drill
- **WHEN** the latest dump is restored on a fresh server
- **THEN** a user can sign in and sees the same investments, savings, debts and transactions as before

### Requirement: Documented release and rollback
The repository SHALL document how to set up a production server, release a tagged version and roll back to the previous tag, including taking a backup first and checking readiness after.

#### Scenario: Release
- **WHEN** the operator follows the release steps for a new tag
- **THEN** a backup is taken, the new version starts and `/actuator/health/readiness` answers UP

#### Scenario: Rollback
- **WHEN** a release misbehaves and the operator follows the rollback steps
- **THEN** the previous tag runs again, restoring the pre-release backup when the release changed data
