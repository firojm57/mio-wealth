# Spec Delta

## Purpose

Defines the automated checks that run on Mio Wealth pull requests and on `main`, so a change that breaks the tests, the build or the Docker image is seen before it is merged or released.

## ADDED Requirements

### Requirement: Checks on every pull request and push to main
The repository SHALL run, on every pull request to `main` and every push to `main`, three checks: the server tests against PostgreSQL, the UI unit tests plus the production UI build, and a Docker image build. Each check SHALL fail when its command fails.

#### Scenario: Failing server test
- **WHEN** a pull request makes a server test fail
- **THEN** the server check on that pull request fails

#### Scenario: Broken UI build
- **WHEN** a pull request breaks the production UI build or exceeds an error-level bundle budget
- **THEN** the UI check fails

#### Scenario: Broken image
- **WHEN** a pull request breaks the `Dockerfile` build
- **THEN** the Docker image check fails

#### Scenario: Healthy change
- **WHEN** a pull request passes all three
- **THEN** all three checks show as passed on the pull request

### Requirement: Server tests include database integration tests
The server check SHALL run every server test, including integration tests that start the application against a PostgreSQL test database created for that run and discarded afterwards. No check SHALL connect to a shared or production database.

#### Scenario: Integration test needs a database
- **WHEN** a server test boots the application and runs the database migrations
- **THEN** it runs in CI against the run's own PostgreSQL test database and its result decides the server check

### Requirement: Docker images are never published
The Docker image check SHALL build the image only. CI SHALL NOT push images to any registry, public or private, and SHALL hold no registry credentials.

#### Scenario: Image built on a pull request or on main
- **WHEN** the Docker image check builds the image
- **THEN** no image is pushed to Docker Hub or any other registry

### Requirement: CI needs no secrets
The checks SHALL run without repository secrets and with read-only repository permissions, so pull requests from forks run the same checks safely.

#### Scenario: Fork pull request
- **WHEN** a pull request comes from a fork
- **THEN** the three checks run and none needs a secret

### Requirement: Dependency updates are proposed
The repository SHALL receive weekly update pull requests for Maven, npm, GitHub Actions and Docker base image dependencies, with minor and patch updates grouped per ecosystem.

#### Scenario: New patch release
- **WHEN** a patch release of a Maven dependency is published
- **THEN** within a week a pull request updates it, grouped with other minor and patch Maven updates
