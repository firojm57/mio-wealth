# Spec Delta

## Purpose

Defines the end-to-end checks, run in a real browser against the real server and database, that prove the main things a Mio Wealth user does still work before a change is merged.

## ADDED Requirements

### Requirement: Main journey passes
The suite SHALL sign up a new user, sign in, add an investment, a saving, a debt and an income entry, check that the overview shows the matching totals, and sign out.

#### Scenario: Totals match
- **WHEN** the test adds an investment of ₹10,000, a saving of ₹5,000 and a debt of ₹2,000
- **THEN** the overview shows those amounts in the matching places, formatted in rupees

### Requirement: Fits phone screens
Every signed-in page and the login and sign-up pages SHALL fit 360×740 and 390×844 viewports without sideways scrolling, and the phone menu SHALL open and close.

#### Scenario: Narrow phone
- **WHEN** each page is opened at 360×740
- **THEN** the page is no wider than the screen and its main heading is visible

### Requirement: Deep links survive reload
Reloading any page's URL while signed in SHALL show that page.

#### Scenario: Reload savings
- **WHEN** a signed-in user reloads `/savings`
- **THEN** the savings page shows

### Requirement: No serious accessibility violations
An automated accessibility scan of each page SHALL find no violations of serious or critical impact.

#### Scenario: Scan investments
- **WHEN** the investments page is scanned
- **THEN** no serious or critical violation is reported

### Requirement: Runs in CI and locally
The suite SHALL run in CI on every pull request to `main`, failing the check when a test fails, and SHALL run locally with one command against an app started with `run.sh`.

#### Scenario: Broken page
- **WHEN** a pull request breaks the savings page
- **THEN** the end-to-end check fails and its report is attached to the run
