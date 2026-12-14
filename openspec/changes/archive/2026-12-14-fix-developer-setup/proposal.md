# Proposal

## Why

A new developer on macOS or Linux cannot run Mio Wealth with one command: `run.bat` is Windows-only, `npm run build:static` calls PowerShell, and `./mvnw` fails with "permission denied" because it is committed without the execute bit. On every OS the run script also fails on a fresh clone because it never installs the UI packages.

## What Changes

- Add `run.sh`, the Linux/macOS counterpart of `run.bat`: install UI packages if missing, build and embed the UI, start the server.
- Make `npm run build:static` cross-platform (Node instead of PowerShell) and use it from both `run.sh` and `run.bat`, so the embed step lives in one place.
- `run.bat` installs UI packages on a fresh clone and drops its own copy logic.
- Commit `server/mvnw` with the execute bit.
- Add `.gitattributes` so `.bat`/`.cmd` keep CRLF and `.sh`/`mvnw` keep LF on every checkout.
- README "Running Modes" documents `run.sh` beside `run.bat`.

## Capabilities

### New Capabilities
- `developer-setup`: how a developer builds and starts the full app locally from a fresh clone on Windows, macOS and Linux.

### Modified Capabilities
<!-- None. -->

## Impact

- Files: new `run.sh` and `.gitattributes`; `run.bat`, `imui/package.json` (`build:static`), `server/mvnw` (mode), `README.md`.
- No application code, API or schema changes.

## Out of scope

- Mandatory secrets and the opt-in `local` profile: `harden-secrets-and-config` (PR #66) updates both run scripts when it lands.
- A dev container or Makefile: two short scripts and `docker compose` are enough.
