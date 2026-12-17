# Tasks

## 1. Cross-platform build

- [x] 1.1 Replace the PowerShell `build:static` script in `imui/package.json` with a Node one-liner that clears and repopulates `server/src/main/resources/static`; verified on Linux: the folder holds only the new build
- [x] 1.2 Set the execute bit on `server/mvnw` (`git update-index --chmod=+x`); verified `./mvnw` runs on Linux
- [x] 1.3 Add `.gitattributes` (CRLF for `*.bat`/`*.cmd`, LF for `*.sh`/`server/mvnw`); verified with `git ls-files --eol`

## 2. Run scripts

- [x] 2.1 Add `run.sh` (prerequisite checks, `npm ci` when `node_modules` is missing, `npm run build:static`, `./mvnw clean spring-boot:run` with the `local` profile); verified from a fresh worktree on Linux: packages installed, UI embedded, `/login` answers 200
- [x] 2.2 Make `run.bat` install packages when missing and call `npm run build:static`; delete its `xcopy` step and the unused `:err_copy` label; verified by review (no Windows host available)

## 3. Docs

- [x] 3.1 Update README "Running Modes" (fat JAR step and the run-script section) for `run.sh`; verified the commands match the scripts

## Workflow follow-up

- Run `run.bat` once on a Windows machine before archiving.
- Archive with `openspec archive fix-developer-setup` after merge.
