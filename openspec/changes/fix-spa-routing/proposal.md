# Proposal

## Why

Refreshing the Debt page, or opening any address the server does not list, shows a raw JSON "401 Authentication required" instead of the app (audit 1.2, screenshot `desktop-debt.png`). The list of app pages is copied by hand into both `SpaController` and `SecurityConfiguration`, `/debt` is missing from both, and every new page will need two more edits. `/robots.txt` also returns 401 and the page has no description for search engines (audit 5.3).

## What Changes

- One rule serves the app: every `GET` outside `/api` that is not a file (no dot in the last path segment) returns `index.html`, and the Angular router decides what to show. `SpaController`'s hand-written page list is deleted.
- Security rules are reduced to three lines: `/api/v1/auth/**` is public, every other `/api/**` call needs a valid token, and everything outside `/api` (the app, its files, `robots.txt`) is public. Both hand-written page lists and the matchers for `/api/v1/savings/**` and `/api/v1/portfolio/**` (endpoints that don't exist) are deleted.
- An unknown `/api/...` path still answers with JSON (401 without a token, 404 with one), never with the app's HTML.
- Add `robots.txt` that allows only the login and sign-up pages, and a meta description in `index.html`.

## Capabilities

### New Capabilities
- `spa-routing`: how the server answers browser page addresses, unknown addresses and API addresses, and which of them need a sign-in.

### Modified Capabilities
<!-- None. -->

## Impact

- Code: `SpaController`, `SecurityConfiguration`; new `imui/public/robots.txt`; `imui/src/index.html`.
- Docs: `docs/security-architecture.md` (access control table), `docs/high-level-architecture.md` (SPA forwarding section).
- No API contract or schema change.

## Out of scope

- Hiding Swagger in production: `harden-auth`.
- Exposing `/actuator/health`: `add-health-and-observability`.
- A not-found page in the app: unknown app addresses go to Overview (or Login when signed out), which is enough for launch.
- Web app manifest and per-page titles: `a11y-basics`.
