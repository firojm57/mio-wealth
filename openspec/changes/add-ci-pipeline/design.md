# Design

## Context

The server uses the Maven wrapper (`server/mvnw`, made executable in `fix-developer-setup`) and its tests boot the full Spring context against PostgreSQL. The UI uses the Angular CLI with `@angular/build:unit-test` (Vitest) and has bundle budgets in `angular.json` (warning at 500 kB, error at 1 MB). The `Dockerfile` builds both in three stages.

## Goals / Non-Goals

**Goals:** catch broken tests, builds and images on every pull request with one short workflow file; be told about dependency updates.

**Non-Goals:** deployment, coverage gates, matrix builds across versions.

## Decisions

1. **One workflow, three jobs.** Reuse the commands developers already run (`./mvnw verify`, `npm ci`, `ng test`, `ng build`, `docker build`); no scripts of our own. Jobs run in parallel so the slowest one sets the time.
2. **PostgreSQL as a service container**, `postgres:16-alpine` (from the official images' ECR Public mirror, `public.ecr.aws/docker/library/`, like every image here, because Docker Hub refused GitHub's runners on Dec 16), as the test database for every test that needs one (today `contextLoads`; later the integration tests that `safe-tenant-migrations` and others add). It lives only for that job and holds no real data. Chosen over Testcontainers because it needs no new test dependency and uses the same database the `local` profile expects, with the same database name, user and password as the `local` profile from PR #66, and a `pg_isready` health check, so the tests run unchanged. The job sets `SPRING_PROFILES_ACTIVE=local`.
3. **Caching with the setup actions' built-in cache** (`actions/setup-java` with `cache: maven`, `actions/setup-node` with `cache: npm` and `cache-dependency-path: imui/package-lock.json`). No separate cache steps.
4. **Docker build with `docker/build-push-action` and `push: false`** on the runner's own Docker engine, so no BuildKit image has to be pulled. The build is retried once when it fails, because Maven Central sometimes answers runners with 429; a real build error fails both attempts. The image stays on the CI runner and is discarded.
5. **UI tests run once:** `npx ng test --watch=false`. Vitest in the unit-test builder uses jsdom, so no browser is needed in CI.
6. **Least privilege:** the workflow sets `permissions: contents: read`, and pins actions to major versions maintained by GitHub or Docker.
7. **Dependabot groups** minor and patch updates per ecosystem into one weekly pull request; major updates come one by one, because they need reading (for example Spring Boot 4 in `upgrade-spring-boot`).

## Risks / Trade-offs

- The bundle is already over the 500 kB warning; warnings do not fail the build, so CI is green until `lazy-load-routes` brings it under. Not turning warnings into errors now, so this change does not block on that one.
- Docker builds take a few minutes; acceptable for a check that catches image breakage before a release.
