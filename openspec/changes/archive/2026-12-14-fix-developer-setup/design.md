# Design

## Context

`run.bat` copied the UI build with `xcopy`, `build:static` copied it with PowerShell, and the Dockerfile copies it with `COPY --from`. Three copies of one step, two of them Windows-only.

## Goals / Non-Goals

**Goals:** one command per OS from a fresh clone; one place that embeds the UI for local runs.

**Non-Goals:** changing the Docker build; adding Make, a dev container or a process manager.

## Decisions

- **Reuse the existing `build:static` npm script** and make it portable with Node's built-in `fs.rmSync`/`fs.cpSync` instead of PowerShell. Both run scripts call it, so the embed logic exists once for local runs. Alternative considered: a copy step in each script (what `run.bat` did); rejected as duplication.
- **`run.sh` is POSIX `sh`**, not bash, with `set -eu` and `exec` for the server so Ctrl+C stops it cleanly. It installs packages only when `imui/node_modules` is missing, so repeat runs stay fast.
- **`.gitattributes`** pins `*.bat`/`*.cmd` to CRLF (cmd can mis-parse labels in LF files) and `*.sh`/`mvnw` to LF.

## Risks / Trade-offs

- [`build:static` deletes and recreates `server/src/main/resources/static`] → it is git-ignored generated output; the path is fixed in the script, never taken from input.
