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
- **WHEN** a new version is released and the user opens or reloads the app
- **THEN** the browser fetches the new `index.html` and the new hashed files

#### Scenario: Every later release
- **WHEN** any later release changes a JavaScript or CSS file
- **THEN** that file has a new name, so no browser uses the old cached copy, with no manual step at release time

#### Scenario: App left open during a release
- **WHEN** a user who had the app open before a release opens a page whose file is no longer on the server
- **THEN** the app reloads once and shows that page from the new release

#### Scenario: No reload loop
- **WHEN** the page file still fails to load after that one reload
- **THEN** the app does not reload again and shows the usual error

#### Scenario: API responses
- **WHEN** the UI calls any `/api/` endpoint
- **THEN** the response is not cacheable
