# developer-setup Specification

## Purpose

Defines how a developer builds and starts the whole app (UI embedded in the server) from a fresh clone with one command on Windows, macOS and Linux.

## Requirements

### Requirement: One command starts the app on every supported OS
The repository SHALL provide a run script for Windows (`run.bat`) and one for Linux and macOS (`run.sh`) that each build the UI, embed it in the server and start the server on port 8080, given Node.js, Java 21 and a reachable PostgreSQL.

#### Scenario: Fresh clone on Linux
- **WHEN** a developer clones the repository on Linux or macOS and runs `./run.sh` with PostgreSQL running
- **THEN** UI packages are installed, the UI is built and embedded, and the app answers on `http://localhost:8080`

#### Scenario: Fresh clone on Windows
- **WHEN** a developer clones the repository on Windows and runs `run.bat` with PostgreSQL running
- **THEN** UI packages are installed, the UI is built and embedded, and the app answers on `http://localhost:8080`

#### Scenario: Missing prerequisite
- **WHEN** Node.js or Java is not installed
- **THEN** the script stops before building and names the missing tool

### Requirement: Build steps are the same on every OS
Embedding the built UI into the server SHALL be one project script that runs unchanged on Windows, macOS and Linux and replaces any previously embedded UI.

#### Scenario: Embed on macOS
- **WHEN** a developer runs `npm run build:static` in `imui` on macOS
- **THEN** the server's static resources contain only the files of the new UI build

### Requirement: Checked-in scripts run as committed
Executable scripts SHALL be committed with the execute bit and with the line endings their platform needs, so they run without manual fixes after a clone.

#### Scenario: Maven wrapper on Linux
- **WHEN** a developer runs `./mvnw -v` in `server` on a fresh Linux clone
- **THEN** it runs without a permission error
