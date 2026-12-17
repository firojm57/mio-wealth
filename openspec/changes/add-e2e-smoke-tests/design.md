# Design

## Context

The app is one Spring Boot jar serving the built UI on port 8080 (`run.sh` builds and starts it). Each new user gets a fresh database schema at sign-up, so tests can create their own user and never share data. `add-ci-pipeline` adds a workflow with a PostgreSQL service pattern this job reuses.

## Goals / Non-Goals

**Goals:** a handful of tests that cover what a real user does and what the audit found broken; runnable locally with one command; stable in CI.

**Non-Goals:** testing every form rule (unit and API tests do that), cross-browser coverage.

## Decisions

1. **Playwright in the existing `imui` project**, not a new package: one `package.json`, one lockfile. `playwright.config.ts` sets `testDir: 'e2e'`, `baseURL` from `E2E_BASE_URL` (default `http://localhost:8080`), Chromium only, `retries: 1` in CI, trace and screenshot on failure.
2. **Own users, no shared data:** the main journey signs up its own user (`e2e_<timestamp>_<random>`) through the sign-up page, since it checks totals from zero. The read-only page checks share one signed-in user per run, created the same way on first use and saved with Playwright's `storageState`, so a retried test's new worker reuses it instead of signing up again (sign-up allows 5 per address in 15 minutes). No clean-up is needed in CI's throwaway database. Locally, the leftover test users are harmless; the README says how to reset the local database if wanted.
3. **Selectors by role and label** (`getByRole`, `getByLabel`), which also proves the labels from `a11y-basics` work. No test IDs added to templates.
4. **Phone check as one loop**: for each page and each of the two sizes, assert `document.documentElement.scrollWidth <= window.innerWidth` and that the page's level-1 heading is there. Investments, cash flow and balance had no heading, so they get a visually hidden `h1` (as the overview has); savings and debt promote their list title to `h1`.
5. **Axe scan as one loop** over the pages with `@axe-core/playwright`, failing on `serious` and `critical` impacts only, so minor items do not block merges while the full audit is pending. Its first run found low contrast in the light theme (amber, green and red text on white) and an avatar button whose name left out its visible initials; the brand amber stays for fills and turns deeper amber as text on light pages, success and danger take deeper shades, and the button is named "<initials> account menu".
6. **CI job:** reuse the server job's PostgreSQL service and `local` profile; build with `npm ci && npm run build:static` and `./mvnw -B -q package -DskipTests`, start the jar in the background, wait for `/actuator/health/readiness`, install Chromium with `npx playwright install --with-deps chromium`, run `npx playwright test`, and upload `playwright-report/` only on failure.

## Risks / Trade-offs

- End-to-end tests can be flaky. Waiting on roles and network responses rather than fixed sleeps, one retry in CI, and traces on failure keep this manageable; a test that flakes twice is fixed or removed, not ignored.
- The CI job adds a few minutes; it runs in parallel with the others.
