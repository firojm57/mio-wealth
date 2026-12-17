# Proposal

## Why

The only way to run Mio Wealth today is `docker compose up` as a developer would: the app is served over plain HTTP on port 8080, PostgreSQL is published on port 5432 to every network the host is on, there are no backups, container logs grow without limit, and nothing says how to release a new version or go back to the old one. People will be storing everything they own here; losing or leaking that data is the worst thing that can happen to the product.

## What Changes

- A production Compose override (`docker-compose.prod.yml`) on top of the existing `docker-compose.yml`:
  - Caddy in front of the app as the only service with published ports (80 and 443), getting and renewing a Let's Encrypt certificate for the configured domain by itself and redirecting HTTP to HTTPS.
  - The app and PostgreSQL publish no ports; they are reachable only on the internal Compose network.
  - Log rotation for every container.
- The base `docker-compose.yml` binds PostgreSQL and the app to `127.0.0.1` only, so a developer machine does not expose the database either.
- The server trusts the proxy's forwarded headers (`server.forward-headers-strategy: framework`), so it sees HTTPS (and sends Spring Security's HSTS header) and the real client IP (needed by the login and sign-up limits in `harden-auth`).
- The server sends a Content-Security-Policy that allows only the app's own scripts, limiting what injected content could do while the sign-in token still lives in the browser.
- Daily database backups with `deploy/backup.sh` (a compressed `pg_dump` of the whole database, all user schemas included), kept for 14 days on the host and copied to off-host storage, plus `deploy/restore.sh` and a restore drill before launch.
- `docs/deployment.md`: choosing a host in an Indian region, first-time server set-up (firewall, SSH keys only, automatic security updates, Docker), the `.env` values, release and rollback steps, and backups.

## Capabilities

### New Capabilities
- `production-deployment`: how the app is exposed, what is reachable from outside, how data is backed up and restored, and how releases happen.

### Modified Capabilities
<!-- None. -->

## Impact

- New: `docker-compose.prod.yml`, `deploy/Caddyfile`, `deploy/backup.sh`, `deploy/restore.sh`, `docs/deployment.md`.
- Changed: `docker-compose.yml` (loopback-only ports), `application.yml` (`server.forward-headers-strategy`), `SecurityConfiguration` (Content-Security-Policy), `.env.example` (`DOMAIN`, `BACKUP_REMOTE`), `imui/angular.json` (no inline critical-CSS handler, see design), `README.md` (link to the deployment guide).
- Firoj's decisions and costs (outside the code): the hosting provider and server size in an Indian region, the domain name, and the off-host backup storage. The guide lists what each needs; nothing is bought by this change.
- Builds on `harden-secrets-and-config` (required secrets), `add-health-and-observability` (health check used after a release) and `safe-tenant-migrations` (a failed migration stops the release).

## Out of scope

- Kubernetes, autoscaling, several app instances or a managed database: one server is enough at launch; the guide notes when to move.
- Publishing images from CI and automatic deploys: releases are built on the server from a git tag until release frequency calls for more.
- A CDN, a web application firewall and uptime monitoring services: can be added in front of Caddy later without code changes.
- Legal pages and consent: `add-legal-and-consent`.
