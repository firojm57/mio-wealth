# Tasks

## 1. Compose and proxy

- [ ] 1.1 Bind PostgreSQL and the app to `127.0.0.1` in `docker-compose.yml`; verify `ss -ltn` shows `127.0.0.1:5432` and `127.0.0.1:8080` only
- [ ] 1.2 Add `deploy/Caddyfile` and `docker-compose.prod.yml` (Caddy on 80/443 with data and config volumes, app ports reset, log rotation on every service); verify on a test server with a real domain: valid certificate, HTTP redirects to HTTPS, 5432 and 8080 unreachable from outside
- [ ] 1.3 Add `DOMAIN` and `BACKUP_REMOTE` to `.env.example` with one-line hints; verify `docker compose -f docker-compose.yml -f docker-compose.prod.yml config` fails clearly without `DOMAIN`

## 2. Server behind the proxy

- [ ] 2.1 Set `server.forward-headers-strategy: framework`; verify through Caddy that the HSTS header is present and that a forged `X-Forwarded-For` does not change the IP the login limiter records
- [ ] 2.2 Add the Content-Security-Policy in `SecurityConfiguration` and set `inlineCritical: false` in the production build; verify every page with the browser console open shows no violations, and a MockMvc test checks the header

## 3. Backups

- [ ] 3.1 Add `deploy/backup.sh` (custom-format dump, mode 600, 14-day local retention, `rclone copy` when `BACKUP_REMOTE` is set) and `deploy/restore.sh`; verify with ShellCheck and a run against the local stack
- [ ] 3.2 Run a restore drill: dump, restore into a fresh database, sign in as a test user and compare their data; verify the numbers match and note the time taken in `docs/deployment.md`

## 4. Docs

- [ ] 4.1 Write `docs/deployment.md` (choosing a host in an Indian region and its size, server set-up, `.env`, cron entry for backups, release, rollback, restore) and link it from `README.md`; verify by following it on a fresh test server
- [ ] 4.2 Update `docs/high-level-architecture.md` with the production layout (Caddy, app, PostgreSQL, backups); verify against the Compose files
