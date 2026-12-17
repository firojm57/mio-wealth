# Tasks

## 1. Server

- [x] 1.1 Replace the path list in `SpaController` with `"/"`, `"/{path:[^.]*}"` and `"/{path:^(?!api$)[^.]*}/**"`; verify `/debt`, `/nope` and `/a/b` return `index.html` and `/main-x.js` is served as a file
- [x] 1.2 Reduce `SecurityConfiguration.authorizeHttpRequests` to `/api/v1/auth/**` permitAll, `/api/**` authenticated, `anyRequest().permitAll()`; delete both page lists, the static-file matchers and the `/api/v1/savings/**` and `/api/v1/portfolio/**` matchers; verify `GET /api/v1/investments` without a token is 401 JSON
- [x] 1.3 Verify with a token that `GET /api/v1/does-not-exist` is 404 JSON

## 2. UI files

- [x] 2.1 Add `imui/public/robots.txt` (allow `/login`, `/signup`; disallow `/`); verify `GET /robots.txt` is 200 without a token
- [x] 2.2 Add a one-sentence `<meta name="description">` to `imui/src/index.html` describing Mio Wealth as a personal wealth tracker; verify it is in the built `index.html`

## 3. Tests and docs

- [x] 3.1 Add a `@WebMvcTest` (or `MockMvc` with the security filter chain) covering: app path → forward to `index.html`; unknown API path without token → 401; `/robots.txt` public; verify `./mvnw test` passes
- [x] 3.2 Update the access control table in `docs/security-architecture.md` to the three rules and state "user data lives only under `/api`"; verify no deleted path is still listed
- [x] 3.3 Update `docs/high-level-architecture.md` section 6 to describe the pattern mapping instead of a per-page mapping; verify the diagram text matches
