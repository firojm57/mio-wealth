# Production Deployment

Mio Wealth runs on one Linux server with Docker Compose: Caddy in front (the only thing reachable from the internet), the app, and PostgreSQL. This guide covers choosing the server, setting it up, the first start, backups, releases, rollback and restore.

```mermaid
graph LR
    Browser["Browser"] -->|"443 HTTPS (80 redirects)"| Caddy
    subgraph Server["Server (firewall: 22, 80, 443 only)"]
        Caddy["caddy<br/>Let's Encrypt certificate"] -->|"app:8080, internal network only"| App["app<br/>Angular + Spring Boot"]
        App -->|"postgres:5432, internal network only"| DB[("postgres<br/>one database, every user's schema")]
        Cron["cron: deploy/backup.sh daily"] -->|pg_dump| DB
    end
    Cron -->|rclone copy| Remote[("Off-host backup storage in India")]
```

## 1. Choose a server

- **Region:** a data centre in India (for example Mumbai, Hyderabad or Bengaluru), so users' data stays in the country and pages load fast.
- **Size at launch:** 2 vCPUs, 4 GB RAM and 40 GB SSD is enough for the app, PostgreSQL and two weeks of backups. Ubuntu 24.04 LTS.
- **You also need:** a domain name, and private object storage in India for off-host backup copies (any provider that `rclone` supports, with provider-side encryption on).
- **When to move beyond one server:** when the database no longer fits comfortably in RAM, start-up outages during releases become a problem, or you need recovery faster than "new server plus restore". Then consider a managed PostgreSQL in the same region and more than one app instance (the sign-in limits are in memory per instance and would need a shared store).

## 2. Set up the server

Run as a user with `sudo`, not as root.

1. **SSH keys only:** copy your key with `ssh-copy-id`, then in `/etc/ssh/sshd_config` set `PasswordAuthentication no` and `PermitRootLogin no`, and `sudo systemctl restart ssh`.
2. **Firewall:** `sudo ufw allow 22/tcp && sudo ufw allow 80/tcp && sudo ufw allow 443 && sudo ufw enable`. Docker publishes only Caddy's ports in production, and the app and database publish none.
3. **Automatic security updates:** `sudo apt install unattended-upgrades && sudo dpkg-reconfigure -plow unattended-upgrades`.
4. **Docker Engine with the Compose plugin:** follow Docker's official install guide for Ubuntu (`docker compose version` must work), and add your user to the `docker` group.
5. **Tools:** `sudo apt install git rclone`.
6. **DNS:** point an `A` record for your domain at the server's IP before the first start, because Caddy asks Let's Encrypt for the certificate as soon as it starts.

## 3. First start

```bash
sudo mkdir -p /opt/mio-wealth && sudo chown "$USER" /opt/mio-wealth
git clone https://github.com/firojm57/mio-wealth.git /opt/mio-wealth
cd /opt/mio-wealth
git checkout <release tag>
cp .env.example .env && chmod 600 .env
```

Fill `.env`:

| Value | What to put |
|---|---|
| `COMPOSE_FILE` | `docker-compose.yml:docker-compose.prod.yml`, so every `docker compose` command on this server uses the production setup |
| `DOMAIN` | your domain, e.g. `miowealth.in` |
| `APP_BASE_URL` | `https://` and your domain, used in password reset e-mails |
| `CORS_ALLOWED_ORIGINS` | the same as `APP_BASE_URL` |
| `POSTGRES_PASSWORD` | `openssl rand -base64 24` |
| `JWT_SECRET` | `openssl rand -base64 48` |
| `SPRING_MAIL_*`, `MAIL_FROM` | your SMTP provider's details, so password reset e-mails go out |
| `BACKUP_REMOTE` | the `rclone` remote and bucket for backup copies (section 4) |
| `API_DOCS_ENABLED` | leave `false` |

Leave `APP_PORT` and `POSTGRES_PORT` as they are; production publishes neither.

```bash
docker compose up -d --build
curl -s https://<domain>/actuator/health/readiness   # {"status":"UP"} once ready
```

Never publish the app's port 8080 in production: the app takes the client IP and HTTPS from the proxy's forwarded headers, so anyone who could reach it directly could fake their IP and get around the sign-in limits.

## 4. Backups

`deploy/backup.sh` writes a compressed dump of the whole database (the shared tables and every user's schema) to `backups/` with owner-only permissions, deletes local dumps older than 14 days, and copies the new dump to `BACKUP_REMOTE` when it is set.

1. Create the bucket (private, in India, provider-side encryption on) with a lifecycle rule that deletes objects after 14 days, because the privacy notice promises deleted accounts leave backups within 14 days. Then `rclone config` to add a remote for it, e.g. named `backups`. Set `BACKUP_REMOTE=backups:<bucket name>` in `.env`.
2. Run it once by hand: `deploy/backup.sh`, then `rclone ls "$BACKUP_REMOTE"` should list the dump.
3. Schedule it daily with `crontab -e` (server cron usually runs in UTC; 21:00 UTC is 02:30 in India):

```cron
0 21 * * * cd /opt/mio-wealth && deploy/backup.sh >> /var/log/mio-wealth-backup.log 2>&1
```

Set a lifecycle rule on the bucket to delete copies older than the period you want to keep (at least 14 days).

## 5. Release a new version

```bash
cd /opt/mio-wealth
deploy/backup.sh                       # always back up first
git fetch --tags && git checkout <new tag>
docker compose up -d --build
curl -s https://<domain>/actuator/health/readiness   # wait for {"status":"UP"}
docker image prune -f
```

The site is down for the app's start-up time (under a minute). If a database migration fails, the app does not start and the schema stays as it was (see [database schema](database-schema.md)); roll back.

## 6. Roll back

```bash
git checkout <previous tag>
docker compose up -d --build
```

Migrations only move forward. If the bad release changed or removed data, also restore the dump taken just before it: `deploy/restore.sh backups/<pre-release dump>`. Anything users saved after that dump is lost, so restore only when the release damaged data.

## 7. Restore

`deploy/restore.sh <dump>` asks you to type `RESTORE`, stops the app, recreates the database from the dump and starts the app again.

**Accounts deleted since the dump come back with it.** Users were promised that deleted data is gone, so after every restore find each deletion made after the dump's time in the app log (`logs/`, kept 30 days), which has a line `Deleted account '<user ID>' and schema '<schema>'`, and remove it again in `psql`: `DELETE FROM user_login WHERE user_id = '<user ID>'; DROP SCHEMA "<schema>" CASCADE;`.

**On a new server** (the old one is lost): set it up with sections 1 to 3 using the same `.env` values (keep a copy of `.env` somewhere safe and private; without the same `JWT_SECRET` everyone just signs in again), copy the latest dump back with `rclone copy "$BACKUP_REMOTE/<dump>" backups/`, then run `deploy/restore.sh backups/<dump>`.

**Restore drill (Dec 2026):** two test users with investments, savings, debts and transactions; dump, delete one saving, restore into a fresh database, sign in. Every user's summary and lists matched the dump exactly. Backup, restore and the app answering ready again took 13 seconds for a small database. On a new server, allow about an hour, most of it for sections 2 and 3. Repeat the drill before launch on the real server, and after any change to the backup scripts.
