# Spec Delta

## Purpose

Defines what a browser downloads on the first visit to Mio Wealth and what it may cache, so the app opens quickly on slow phone connections and never shows a stale version after a release.

## ADDED Requirements

### Requirement: Pages load on demand
The first page load SHALL download only the app shell and the page being opened; other pages SHALL be downloaded the first time the user opens them. The initial bundle SHALL stay under the build's warning budget.

#### Scenario: Login on a phone
- **WHEN** a new visitor opens the login page
- **THEN** the investments, cash flow, savings, debt and balance page code is not downloaded

#### Scenario: Build budget
- **WHEN** the production UI is built
- **THEN** the build reports no initial bundle budget warning

### Requirement: Hashed files are cached, the page is not
Built JavaScript, CSS and font files whose names contain a content hash SHALL be served with `Cache-Control: public, max-age=31536000, immutable`. `index.html` SHALL be served with `no-store`.

#### Scenario: Second visit
- **WHEN** a user returns the next day with no new release
- **THEN** the browser loads the JavaScript and CSS from its cache

#### Scenario: After a release
- **WHEN** a new version is released and the user reloads
- **THEN** the browser fetches the new `index.html` and the new hashed files

#### Scenario: API responses
- **WHEN** the UI calls any `/api/` endpoint
- **THEN** the response is not cacheable
