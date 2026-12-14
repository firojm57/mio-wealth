# Proposal

## Why

The repository has no automated checks (no `.github/workflows`). Every change, including the launch changes proposed alongside this one, reaches `main` without anyone running the server tests, the UI tests, a production build or a Docker build. Several of those launch changes add tests that only help if something runs them. Dependencies (Spring Boot, Angular, the JRE and Node images) also get security fixes that nobody is told about today.

## What Changes

- One GitHub Actions workflow runs on every pull request to `main` and every push to `main`, with three jobs in parallel:
  - **Server:** Java 21, `./mvnw -B verify`, which runs every server test: unit tests and the integration tests that boot the app against a database. The database is a throwaway PostgreSQL 16 service container that exists only for that run.
  - **UI:** Node 22, `npm ci`, unit tests once (no watch), and the production build, which also enforces the existing bundle budgets.
  - **Docker image:** builds the `Dockerfile` to catch a broken image before a release. The image is never pushed to any registry, public or private, and the workflow has no registry login.
- Dependabot opens weekly update pull requests for Maven, npm, GitHub Actions and the Docker base images, grouping minor and patch updates so there are few of them.
- The README shows the CI status.

## Capabilities

### New Capabilities
- `continuous-integration`: which checks run on which events, and what they must cover.

### Modified Capabilities
<!-- None. -->

## Impact

- New: `.github/workflows/ci.yml`, `.github/dependabot.yml`.
- `README.md`: status badge and a line on what CI runs.
- Repository setting (Firoj's step, outside the code): require the three checks before merging to `main`.
- Depends on `harden-secrets-and-config` (PR #66), whose `local` profile lets the server tests run with no secrets in the environment.

## Out of scope

- Deploying from CI or publishing images to any registry: production builds the image on its own server from a git tag (`setup-production-deployment`), so no registry is needed.
- End-to-end browser tests: `add-e2e-smoke-tests` adds them as a fourth job.
- Code coverage targets, static analysis services and lint rules: no linter is configured today; adding one is a separate decision.
