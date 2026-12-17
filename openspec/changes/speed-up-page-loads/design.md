# Design

## Context

`app.routes.ts` imports every page component eagerly. The production build writes `main-<hash>.js`, `styles-<hash>.css` and (after this change) `chunk-<hash>.js` files to the root of the static folder, plus `media/` for fonts. Spring Security's default header writer adds `Cache-Control: no-cache, no-store, max-age=0, must-revalidate` only when the response has no `Cache-Control` yet. There is no `WebMvcConfigurer` today.

## Goals / Non-Goals

**Goals:** smaller first download, caching of files that can never change, no stale app after this or any later release, with nothing to do per release.

**Non-Goals:** SSR, offline mode, preloading strategies tuned per page.

## Decisions

1. **`loadComponent` for every page route** (`login`, `signup` included, since the shell is all the first paint needs). Use the default `NoPreloading`; pages are small and phones on metered data should not download pages the user never opens.
2. **Cache headers in Spring, not only in the proxy**, so the behaviour is the same with `run.sh`, Docker and production. A new `StaticResourceConfiguration implements WebMvcConfigurer` adds one resource handler for `/*.js`, `/*.css` and `/media/**` from `classpath:/static/` with `CacheControl.maxAge(365, DAYS).cachePublic().immutable()`. Because the header is then already set, Spring Security leaves it alone. `index.html` is not matched, so it keeps `no-store` and every visit picks up the newest hashed file names. One class, about fifteen lines; no interface.
3. **Translations on the v17 API:** `provideTranslateService({ fallbackLang: 'en', lang: 'en' })` replaces `defaultLanguage`, and the constructor calls in `app.ts` go. Behaviour is the same; the deprecation warnings go.
4. **Why it stays right for every future release.** Freshness depends on file names, not on version numbers or anyone remembering a step: `angular.json` has `"outputHashing": "all"`, so a file whose content changes gets a new name in every build, and a file that did not change keeps its name and stays validly cached. `index.html` is never cached, so each visit after a release reads the new names. The Docker image carries the whole static folder, and Caddy (`deploy/Caddyfile`) passes the app's headers through without adding its own. Two tests keep this true: the server test in task 2.1 checks the headers, and a UI test checks `outputHashing` is still `all` in the production configuration, so a later edit that breaks it fails CI.
5. **Reload once when a page file from the old release is gone.** A user who keeps the app open across a release still runs the old `index.html`; opening a page they have not visited yet asks for an old chunk the new image no longer has. `provideRouter(routes, withComponentInputBinding(), withNavigationErrorHandler(...))` in `app.config.ts` catches that one error (the chunk-load failure Angular reports for a missing lazy file) and does a full reload to the same URL, which loads the new release. A `sessionStorage` flag allows one reload per URL, so a real outage shows the normal error instead of a reload loop; the flag is cleared after the next successful navigation. Other navigation errors are left as they are. About fifteen lines in `app.config.ts`, no new service.
6. **Budget:** after the split, set `maximumWarning` for `initial` to the measured size rounded up to the next 50 kB, keeping `maximumError` at 1 MB.

## Risks / Trade-offs

- A user with the app open during a release may request an old chunk that no longer exists. Handled by decision 5: the app reloads once to the new release, and the user lands on the page they asked for. Unsaved text in an open form on the current page is not affected, because the reload happens only when opening another page.
- `/media/**` holds only hashed files in Angular's output; if a non-hashed file is ever added there it would be cached for a year. Documented in `docs/low-level-design.md`.
