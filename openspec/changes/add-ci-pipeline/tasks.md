# Tasks

## 1. Workflow

- [ ] 1.1 Add `.github/workflows/ci.yml` triggered on `pull_request` and `push` to `main`, with `permissions: contents: read`; verify it appears on a test pull request
- [ ] 1.2 Server job: `setup-java` 21 (Temurin, Maven cache), `postgres:16-alpine` service with the `local` profile's database login and a `pg_isready` health check, `SPRING_PROFILES_ACTIVE=local`, `./mvnw -B verify` in `server/`; verify the log shows `contextLoads` passing against the service database, then red with a deliberately failing test on a scratch branch
- [ ] 1.3 UI job: `setup-node` 22 (npm cache on `imui/package-lock.json`), `npm ci`, `npx ng test --watch=false`, `npm run build`; verify green, then red with a deliberately failing spec on a scratch branch
- [ ] 1.4 Docker job: `docker/setup-buildx-action` and `docker/build-push-action` with `push: false` and the GitHub Actions cache, no registry login step; verify green, no image is published under the repository's Packages, and a second run is faster

## 2. Dependency updates

- [ ] 2.1 Add `.github/dependabot.yml` for `maven` (`/server`), `npm` (`/imui`), `github-actions` (`/`) and `docker` (`/`), weekly, grouping minor and patch per ecosystem; verify GitHub lists the four ecosystems under Dependabot

## 3. Docs and settings

- [ ] 3.1 Add the CI badge and a line on what CI runs to `README.md`; verify the badge renders
- [ ] 3.2 Ask Firoj to make the three checks required for `main` in the repository settings; verify a pull request shows them as required
