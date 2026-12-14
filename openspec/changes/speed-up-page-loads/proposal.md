# Proposal

## Why

The whole UI ships as one `main` file of about 540 kB, above the project's own 500 kB budget warning, so a phone on a slow connection downloads every screen before it can show the login page. On top of that, nothing is ever cached: Spring Security adds `Cache-Control: no-cache, no-store` to every response, including the JavaScript and CSS files whose names already change with each build, so every visit downloads everything again. The translation set-up also uses ngx-translate calls that are deprecated in the installed version 17.

## What Changes

- Each page is loaded when first opened (`loadComponent` in `app.routes.ts`), so the first download holds only the app shell and the login page.
- Built JavaScript, CSS and font files, whose names contain a content hash, are served with a one-year immutable cache header; `index.html` and API responses keep `no-store`, so users always get the latest release.
- The ngx-translate set-up uses the version 17 options (`fallbackLang`, `lang`) in `app.config.ts`, deleting the deprecated `setDefaultLang`/`use` calls from `app.ts`.
- The initial bundle budget warning is lowered to what the app needs after the split, so growth is noticed early.

## Capabilities

### New Capabilities
- `page-loading`: what is downloaded on first visit and what browsers may cache.

### Modified Capabilities
<!-- None. -->

## Impact

- UI: `app.routes.ts`, `app.config.ts`, `app.ts`, `app.spec.ts`, `angular.json` (budgets).
- Server: new `StaticResourceConfiguration` (`WebMvcConfigurer`) for cache headers on hashed files.
- Docs: `docs/high-level-architecture.md` (caching), `docs/low-level-design.md` (routes are lazy).

## Out of scope

- Server-side rendering or pre-rendering: the app is behind a sign-in, so search engines and first paint gain little.
- A service worker for offline use.
- Image optimisation: the app has almost no images.
