#!/usr/bin/env bash
# Full database backup (every user's schema) to backups/, kept 14 days, copied off the server when BACKUP_REMOTE is set.
# Run from cron daily and before every release:  deploy/backup.sh
set -euo pipefail
cd "$(dirname "$0")/.."

remote="${BACKUP_REMOTE:-$(sed -n 's/^BACKUP_REMOTE=//p' .env 2>/dev/null || true)}"
umask 077
mkdir -p backups
file="backups/mio-wealth-$(date -u +%Y%m%dT%H%M%SZ).dump"

docker compose exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$file.part"
mv "$file.part" "$file"
find backups -name 'mio-wealth-*.dump' -mtime +13 -delete

if [ -n "$remote" ]; then
  rclone copy "$file" "$remote"
fi
echo "Backup written: $file${remote:+ (copied to $remote)}"
