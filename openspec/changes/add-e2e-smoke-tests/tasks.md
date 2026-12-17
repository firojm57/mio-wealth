# Tasks

## 1. Set-up

- [x] 1.1 Add `@playwright/test` and `@axe-core/playwright` as dev dependencies, `playwright.config.ts`, the `e2e` npm script and report folders in `.gitignore`; verify `npm run e2e -- --list` lists the tests

## 2. Tests

- [x] 2.1 Write the main journey (own user per file, role and label selectors); verify it passes against `run.sh` and fails when the savings save button is broken on purpose
- [x] 2.2 Write the phone-width loop for both sizes and the menu open/close; verify it fails on the current `main` layout before `fix-mobile-layout` and passes after (passes on this branch; the run against the old layout was not repeated, since `fix-mobile-layout` is already built in #68)
- [x] 2.3 Write the deep-link reload loop; verify it passes
- [x] 2.4 Write the axe loop (serious and critical only); verify it passes after `a11y-basics`

## 3. CI

- [ ] 3.1 Add the e2e job to `.github/workflows/ci.yml` (PostgreSQL service, build, start, wait for readiness, Chromium, upload the report on failure); verify green on a pull request and red with a report on a deliberately broken branch

## 4. Docs

- [x] 4.1 Document how to run the suite and what it covers in `README.md` and `docs/low-level-design.md`; verify by following the README on a clean checkout
