# Tasks

## 1. Compose and proxy

- [x] 1.1 Bind PostgreSQL and the app to `127.0.0.1` in `docker-compose.yml`; verify `ss -ltn` shows `127.0.0.1:5432` and `127.0.0.1:8080` only
  - Verified with the Compose stack: `docker port` shows `127.0.0.1:55432` and `127.0.0.1:18080`; both closed on the host's network address.
- [ ] 1.2 Add `deploy/Caddyfile` and `docker-compose.prod.yml` (Caddy on 80/443 with data and config volumes, app ports reset, log rotation on every service); verify on a test server with a real domain: valid certificate, HTTP redirects to HTTPS, 5432 and 8080 unreachable from outside
  - Verified locally with Caddy 2.6 and `DOMAIN=localhost`: HTTP answers 308 to HTTPS, HTTPS serves with HSTS and CSP, and the prod config publishes only Caddy's 80/443 with log rotation on all three services. A real domain and certificate need the server.
- [x] 1.3 Add `DOMAIN` and `BACKUP_REMOTE` to `.env.example` with one-line hints; verify `docker compose -f docker-compose.yml -f docker-compose.prod.yml config` fails clearly without `DOMAIN`
  - Verified: without `DOMAIN` the prod config stops with "DOMAIN is required, e.g. miowealth.in".

## 2. Server behind the proxy

- [x] 2.1 Set `server.forward-headers-strategy: framework`; verify through Caddy that the HSTS header is present and that a forged `X-Forwarded-For` does not change the IP the login limiter records
  - Verified through Caddy: HSTS present; six sign-ups each with a different forged `X-Forwarded-For` hit the per-IP limit on the sixth (straight to the app port they did not, which is why it is never published).
- [x] 2.2 Add the Content-Security-Policy in `SecurityConfiguration` and set `inlineCritical: false` in the production build; verify every page with the browser console open shows no violations, and a MockMvc test checks the header
  - Verified: every page of the production build served by Spring, including the add dialogs, shows no CSP violation; an injected inline script did not run; two MockMvc tests check CSP and HSTS.

## 3. Backups

- [x] 3.1 Add `deploy/backup.sh` (custom-format dump, mode 600, 14-day local retention, `rclone copy` when `BACKUP_REMOTE` is set) and `deploy/restore.sh`; verify with ShellCheck and a run against the local stack
  - Verified: ShellCheck clean; a dump with mode 600, 14-day retention (a 15-day-old dump deleted, a 10-day-old one kept), `rclone copy` to a test remote.
- [x] 3.2 Run a restore drill: dump, restore into a fresh database, sign in as a test user and compare their data; verify the numbers match and note the time taken in `docs/deployment.md`
  - Verified: two users, restore into a fresh database after deleting a saving; summaries and every list matched; 13 s in total. Repeat on the real server before launch.

## 4. Docs

- [ ] 4.1 Write `docs/deployment.md` (choosing a host in an Indian region and its size, server set-up, `.env`, cron entry for backups, release, rollback, restore) and link it from `README.md`; verify by following it on a fresh test server
  - Guide written; following it on a fresh test server needs the server.
- [x] 4.2 Update `docs/high-level-architecture.md` with the production layout (Caddy, app, PostgreSQL, backups); verify against the Compose files
