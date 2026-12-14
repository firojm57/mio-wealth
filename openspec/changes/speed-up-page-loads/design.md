# Design

## Context

`app.routes.ts` imports every page component eagerly. The production build writes `main-<hash>.js`, `styles-<hash>.css` and (after this change) `chunk-<hash>.js` files to the root of the static folder, plus `media/` for fonts. Spring Security's default header writer adds `Cache-Control: no-cache, no-store, max-age=0, must-revalidate` only when the response has no `Cache-Control` yet. There is no `WebMvcConfigurer` today.

## Goals / Non-Goals

**Goals:** smaller first download, caching of files that can never change, no stale app after a release.

**Non-Goals:** SSR, offline mode, preloading strategies tuned per page.

## Decisions

1. **`loadComponent` for every page route** (`login`, `signup` included, since the shell is all the first paint needs). Use the default `NoPreloading`; pages are small and phones on metered data should not download pages the user never opens.
2. **Cache headers in Spring, not only in the proxy**, so the behaviour is the same with `run.sh`, Docker and production. A new `StaticResourceConfiguration implements WebMvcConfigurer` adds one resource handler for `/*.js`, `/*.css` and `/media/**` from `classpath:/static/` with `CacheControl.maxAge(365, DAYS).cachePublic().immutable()`. Because the header is then already set, Spring Security leaves it alone. `index.html` is not matched, so it keeps `no-store` and every visit picks up the newest hashed file names. One class, about fifteen lines; no interface.
3. **Translations on the v17 API:** `provideTranslateService({ fallbackLang: 'en', lang: 'en' })` replaces `defaultLanguage`, and the constructor calls in `app.ts` go. Behaviour is the same; the deprecation warnings go.
4. **Budget:** after the split, set `maximumWarning` for `initial` to the measured size rounded up to the next 50 kB, keeping `maximumError` at 1 MB.

## Risks / Trade-offs

- A user with the app open during a release may request an old chunk that no longer exists; the router then fails to load the page. Acceptable at launch: a reload fixes it. If it is seen in the logs, add a router error handler that reloads once.
- `/media/**` holds only hashed files in Angular's output; if a non-hashed file is ever added there it would be cached for a year. Documented in `docs/low-level-design.md`.
