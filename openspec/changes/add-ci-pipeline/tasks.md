# Tasks

## 1. Workflow

- [x] 1.1 Add `.github/workflows/ci.yml` triggered on `pull_request` and `push` to `main`, with `permissions: contents: read`; verify it appears on a test pull request
  - Verified: the CI run appeared on PR #68 (run 1, all three jobs green).
- [ ] 1.2 Server job: `setup-java` 21 (Temurin, Maven cache), `postgres:16-alpine` service with the `local` profile's database login and a `pg_isready` health check, `SPRING_PROFILES_ACTIVE=local`, `./mvnw -B verify` in `server/`; verify the log shows `contextLoads` passing against the service database, then red with a deliberately failing test on a scratch branch
  - Green verified: 110 server tests, including the integration tests and `contextLoads`, passed against the service database in 1 min 26 s. The red check needs a scratch pull request, which was not opened.
- [ ] 1.3 UI job: `setup-node` 22 (npm cache on `imui/package-lock.json`), `npm ci`, `npx ng test --watch=false`, `npm run build`; verify green, then red with a deliberately failing spec on a scratch branch
  - Green verified (tests and production build, 28 s). The red check needs a scratch pull request, which was not opened.
- [x] 1.4 Docker job: `docker/setup-buildx-action` and `docker/build-push-action` with `push: false` and the GitHub Actions cache, no registry login step; verify green, no image is published under the repository's Packages, and a second run is faster
  - Verified: green in 4 min 19 s with no login step and a read-only token, so nothing can be published; the second run on PR #68 reuses the GitHub Actions cache.

## 2. Dependency updates

- [ ] 2.1 Add `.github/dependabot.yml` for `maven` (`/server`), `npm` (`/imui`), `github-actions` (`/`) and `docker` (`/`), weekly, grouping minor and patch per ecosystem; verify GitHub lists the four ecosystems under Dependabot
  - File added and GitHub parsed it (its check passed); Dependabot lists ecosystems only once the file is on `main`.

## 3. Docs and settings

- [ ] 3.1 Add the CI badge and a line on what CI runs to `README.md`; verify the badge renders
  - Badge and line added; the badge shows a status once CI runs on `main`.
- [ ] 3.2 Ask Firoj to make the three checks required for `main` in the repository settings; verify a pull request shows them as required
  - Firoj's step after merge: Settings, Branches, rule for `main`, require "Server tests", "UI tests and build" and "Docker image build".
