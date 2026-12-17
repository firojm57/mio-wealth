# Proposal

## Why

Unit tests check pieces; nothing checks that a real person can sign up, record what they own and see it on the overview, in a real browser, against the real server and database. The audit's worst findings (the phone layout pushed off screen, deep links failing on refresh, dead buttons) were all invisible to the existing tests and only found by clicking through the app. A short end-to-end suite run in CI keeps those from coming back.

## What Changes

- Playwright tests in `imui/e2e/` that run against a started app:
  - **Main journey:** sign up a new user, sign in, add an investment, a saving, a debt and an income entry, see the totals on the overview, sign out.
  - **Phone width:** at 360×740 and 390×844, every page fits the screen with no sideways scrolling and the menu opens and closes.
  - **Deep links:** reloading each page's URL while signed in shows that page.
  - **Accessibility scan:** each page has no serious or critical axe violations.
- A fourth CI job starts PostgreSQL and the app and runs the suite in Chromium, keeping the Playwright report when it fails.
- An npm script (`npm run e2e`) runs the suite locally against `run.sh`.

## Capabilities

### New Capabilities
- `smoke-tests`: the end-to-end checks that must pass before a change is merged.

### Modified Capabilities
<!-- None. -->

## Impact

- UI project: `@playwright/test` and `@axe-core/playwright` as dev dependencies, `imui/playwright.config.ts`, `imui/e2e/*.spec.ts`, `package.json` script, `.gitignore` (reports).
- CI: new job in `.github/workflows/ci.yml` (from `add-ci-pipeline`).
- Docs: `README.md` (how to run), `docs/low-level-design.md` (what the suite covers).
- Assumes the launch changes are in, since it tests their behaviour (savings and debt pages, phone layout, deep links, labels from `a11y-basics`).

## Out of scope

- Firefox and Safari runs: Chromium covers the layout and flows; add WebKit later if phone users report Safari issues.
- Visual screenshot comparison: brittle while the design is still settling.
- Load and performance tests.
