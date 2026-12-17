# Tasks

## 1. UI

- [ ] 1.1 Change every page route in `app.routes.ts` to `loadComponent` and delete the eager component imports; verify the build lists one lazy chunk per page and the login page loads none of them (browser network panel)
- [ ] 1.2 Move translations to `provideTranslateService({ fallbackLang: 'en', lang: 'en' })` and delete `setDefaultLang`/`use` from `app.ts` (and the `use` call in `app.spec.ts` if no longer needed); verify text still appears translated and the tests pass
- [ ] 1.3 Add `withNavigationErrorHandler` in `app.config.ts` that reloads once per URL on a chunk-load error (guarded by a `sessionStorage` flag, cleared after a successful navigation) and ignores other errors; verify with a spec test: a chunk-load error reloads once, a second one for the same URL does not, another error does not reload
- [ ] 1.4 Add a spec test that reads `angular.json` and checks the production configuration keeps `"outputHashing": "all"`; verify it fails if the value is changed
- [ ] 1.5 Lower the `initial` budget warning in `angular.json` to the measured size rounded up to 50 kB; verify `npm run build` shows no budget warning

## 2. Server

- [ ] 2.1 Add `StaticResourceConfiguration` with the cache rule for `/*.js`, `/*.css` and `/media/**`; verify a MockMvc or `curl -I` check: hashed JS has `max-age=31536000, immutable`, `/` and `/investments` have `no-store`, `/api/v1/...` has `no-store`

## 3. Docs

- [ ] 3.1 Note lazy routes, the caching rule, why it holds for every release and the reload-once handler (including "only hashed files under `/media/`") in `docs/low-level-design.md` and `docs/high-level-architecture.md`; verify against the code
