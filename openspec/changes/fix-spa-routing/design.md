# Design

## Context

`SpaController` forwards eleven hard-coded paths to `index.html`; `SecurityConfiguration` permits the same eleven plus static file patterns and requires authentication for everything else, including unknown paths. Spring therefore rejects `/debt` and `/nope` with the JSON entry point before any controller runs.

## Goals / Non-Goals

**Goals:** a new Angular route needs no server change; API errors stay JSON; static files and `robots.txt` load without a token.

**Non-Goals:** server-side rendering; changing how the JWT filter works.

## Decisions

- **Extend `SpaController` with path patterns instead of a list.** Mapping: `"/"`, `"/{path:[^.]*}"` and `"/{path:^(?!api$)[^.]*}/**"`. Literal mappings (existing REST controllers, springdoc's `/v3/api-docs`) are more specific and still win; paths with a dot fall through to the static resource handler; `/api/...` is excluded so unknown API calls are not turned into HTML. Alternative considered: a `PathResourceResolver` fallback in a new `WebMvcConfigurer`; rejected as more code and a new class.
- **Invert the security rules.** `/api/v1/auth/**` permitAll, `/api/**` authenticated, `anyRequest().permitAll()`. Nothing outside `/api` carries user data: the app shell is public HTML and JS, and data is fetched from `/api` with a token. Actuator web exposure stays at Spring's default (`health` only), so no data endpoint becomes public.
- **Reuse Angular's `public/` folder** for `robots.txt`; it is copied into the build and served by the static handler.

## Risks / Trade-offs

- [A future non-API endpoint outside `/api` would be public by default] → the security doc states the rule "data lives under `/api`"; `SecurityConfiguration` keeps a one-line comment saying the same.
- [`anyRequest().permitAll()` also opens Swagger] → it is already public today; `harden-auth` disables it in production.
