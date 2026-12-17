# Spec Delta

## Purpose

Defines how the server answers browser page addresses, unknown addresses and API addresses, and which of them need a sign-in, so reloads and deep links always open the app.

## ADDED Requirements

### Requirement: Every app address opens the app
A browser `GET` for any path outside `/api` whose last segment has no file extension SHALL return the app's `index.html` with status 200, without a sign-in, whether or not the path is a known page.

#### Scenario: Reload the Debt page
- **WHEN** a signed-in user reloads the browser on `/debt`
- **THEN** the app loads and shows the Debt page

#### Scenario: Unknown address
- **WHEN** a visitor opens `/nope`
- **THEN** the app loads and its router sends them to Overview, or to Login when signed out

#### Scenario: New page needs no server change
- **WHEN** a developer adds an Angular route `/savings`
- **THEN** reloading `/savings` opens the app with no server code change

### Requirement: API calls keep JSON answers
Every path under `/api` except `/api/v1/auth/**` SHALL require a valid token, and an unmatched API path SHALL answer with a JSON error, never with the app's HTML.

#### Scenario: API call without a token
- **WHEN** a client calls `GET /api/v1/investments` without a token
- **THEN** the answer is 401 with a JSON body

#### Scenario: Unknown API path with a token
- **WHEN** a signed-in client calls `GET /api/v1/does-not-exist`
- **THEN** the answer is 404 with a JSON body

### Requirement: Search engines see only public pages
The server SHALL serve `/robots.txt` without a sign-in, allowing `/login` and `/signup` and disallowing everything else, and `index.html` SHALL carry a meta description of the product.

#### Scenario: Crawler reads robots.txt
- **WHEN** a crawler requests `/robots.txt`
- **THEN** it gets 200 with rules that allow only `/login` and `/signup`
