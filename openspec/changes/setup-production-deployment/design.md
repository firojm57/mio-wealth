# Design

## Context

`docker-compose.yml` defines `postgres` (published on `${POSTGRES_PORT:-5432}`) and `app` (published on `${APP_PORT:-8080}`), with a `pg_isready` health check and `restart: unless-stopped`. The `Dockerfile` runs the jar as a non-root user on a JRE image. Spring Security already sends its default headers (including HSTS, but only on requests it sees as secure). The server has no forwarded-header handling, so behind any proxy it would see HTTP and the proxy's IP.

## Goals / Non-Goals

**Goals:** HTTPS only; nothing but the proxy reachable from outside; data recoverable after losing the server; a written, repeatable release and rollback; the least new code and configuration.

**Non-Goals:** high availability, zero-downtime releases, infrastructure as code for a specific provider.

## Decisions

1. **Extend the existing Compose file with an override** instead of a second full file. `docker-compose.prod.yml` adds `caddy`, resets the app's published ports with Compose's `!reset` tag, and adds a `logging` block (`json-file`, `max-size: 10m`, `max-file: 5`) to each service. Production runs `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build`; on the server `.env` sets `COMPOSE_FILE=docker-compose.yml:docker-compose.prod.yml`, so plain `docker compose` commands (and the backup scripts) use both files.
2. **Caddy as the proxy.** Its whole configuration is three lines (`{$DOMAIN} { reverse_proxy app:8080 }` plus `encode`), it obtains and renews certificates by itself and redirects HTTP to HTTPS. It does not trust `X-Forwarded-For` from clients by default, so the client IP the app sees cannot be forged. Certificates live in a named volume so restarts do not hit Let's Encrypt limits.
3. **Loopback-only ports in the base file** (`127.0.0.1:${POSTGRES_PORT:-5432}:5432`, same for the app): developers keep local access, and a laptop on public Wi-Fi no longer offers its database to the network.
4. **`server.forward-headers-strategy: framework`** in `application.yml`. Safe only because, in production, the app's port is reachable from Caddy alone; the guide and the spec state that the app port must never be published there.
5. **Content-Security-Policy via the existing `SecurityConfiguration`**: `default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'`. Angular component styles are inline, hence `'unsafe-inline'` for styles only. The Angular build's critical-CSS inlining adds an inline `onload` handler that `script-src 'self'` blocks, so set `optimization.styles.inlineCritical: false` for production. Fonts or images from other hosts, if any, are found during verification and either bundled or added explicitly.
6. **Backups with `pg_dump` from the running container.** `deploy/backup.sh` runs `docker compose exec -T postgres pg_dump -Fc`, writes `backups/mio-wealth-<UTC timestamp>.dump` with mode 600, deletes local dumps older than 14 days, and, when `BACKUP_REMOTE` is set, copies the file with `rclone copy` to that remote (an object storage bucket in India chosen by Firoj, private, with provider-side encryption). The host's cron runs it daily and before every release. `deploy/restore.sh <file>` restores into a fresh database. One database holds every user's schema, so one dump covers everyone.
7. **Releases from git tags, built on the server.** Steps: back up, `git fetch --tags && git checkout <tag>`, start with the command from decision 1, wait for `/actuator/health/readiness` to answer UP. Rollback: check out the previous tag and start again. Flyway migrations only move forward, so a rollback across a migration that removed or changed data needs the pre-release backup; the guide says so, and migration authors keep changes additive where they can.
8. **Host set-up is documentation, not code**: firewall allowing only 22, 80 and 443; SSH keys only, no root login; automatic security updates; Docker Engine with the Compose plugin; `.env` with mode 600.

## Risks / Trade-offs

- One server is a single point of failure; recovery time is "new server plus restore", roughly an hour with the guide. Acceptable at launch, and the drill measures it.
- A release has a short outage while the new container starts (about the start-up time). Acceptable at launch.
- The CSP may block something the app loads today (for example a web font). Verification opens every page with the browser console open before the change is done.
