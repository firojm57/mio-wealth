#!/usr/bin/env bash
# Replaces the database with a dump from deploy/backup.sh. The app is stopped while it runs.
#   deploy/restore.sh backups/mio-wealth-<time>.dump
set -euo pipefail
cd "$(dirname "$0")/.."

file="${1:?usage: deploy/restore.sh backups/mio-wealth-<time>.dump}"
[ -f "$file" ] || { echo "No such file: $file" >&2; exit 1; }

read -r -p "This replaces all data with $file. Type RESTORE to continue: " answer
[ "$answer" = RESTORE ] || { echo "Cancelled."; exit 1; }

docker compose stop app
docker compose exec -T postgres sh -c 'dropdb -U "$POSTGRES_USER" --if-exists "$POSTGRES_DB" && createdb -U "$POSTGRES_USER" "$POSTGRES_DB"'
docker compose exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --no-owner --exit-on-error' < "$file"
docker compose start app
echo "Restored $file. Check readiness: curl -s https://\$DOMAIN/actuator/health/readiness"
