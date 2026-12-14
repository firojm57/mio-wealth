#!/usr/bin/env sh
# Mio Wealth (Linux/macOS): build the Angular UI, embed it in the server and start Spring Boot.
set -eu
cd "$(dirname "$0")"

command -v npm >/dev/null 2>&1 || { echo "[ERROR] npm not found. Install Node.js 20+ from https://nodejs.org/" >&2; exit 1; }
command -v java >/dev/null 2>&1 || { echo "[ERROR] java not found. Install Java 21." >&2; exit 1; }

echo "[1/2] Building the Angular UI and embedding it in the server..."
[ -d imui/node_modules ] || (cd imui && npm ci)
(cd imui && npm run build:static)

echo "[2/2] Starting Spring Boot on http://localhost:8080 (needs PostgreSQL on 5432, e.g. 'docker compose up -d postgres')"
cd server
# Local development defaults (DB login, dev-only JWT secret) live in application-local.yml
SPRING_PROFILES_ACTIVE=local exec ./mvnw clean spring-boot:run
