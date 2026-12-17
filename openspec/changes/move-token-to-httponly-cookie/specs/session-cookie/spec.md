# Spec Delta

## Purpose

Defines how a signed-in session is carried between the browser and the Mio Wealth server so that page scripts cannot read it, other sites cannot use it, and signing out ends it in the browser.

## ADDED Requirements

### Requirement: Session cookie on sign-in
On successful sign-in, the server SHALL set the session token in an `HttpOnly`, `SameSite=Strict` cookie scoped to `/api`, marked `Secure` in every environment except local development, with a lifetime equal to the token's. The response body SHALL NOT contain the token.

#### Scenario: Sign in
- **WHEN** a user signs in with correct details
- **THEN** the response sets the session cookie with those attributes
- **AND** the body contains the user ID and profile but no token

#### Scenario: Page script
- **WHEN** a script on the page reads `document.cookie`, `localStorage` and `sessionStorage`
- **THEN** it finds no session token and no profile

### Requirement: Cookie is the only credential
The server SHALL authenticate API requests only from the session cookie and SHALL ignore an `Authorization` header.

#### Scenario: Bearer header
- **WHEN** a request to `/api/v1/investments` carries a valid token in `Authorization: Bearer` and no cookie
- **THEN** the answer is 401

### Requirement: Protection from cross-site requests
API requests that change data SHALL be rejected with 403 unless they carry the CSRF token the server issued to that browser.

#### Scenario: Forged form post
- **WHEN** another site submits a form that posts to `/api/v1/investments`
- **THEN** no investment is created

#### Scenario: Normal use
- **WHEN** the user adds an investment in the app
- **THEN** it is saved

### Requirement: Sign-out clears the session
`POST /api/v1/auth/logout` SHALL clear the session cookie, and the UI SHALL call it when the user signs out.

#### Scenario: Sign out
- **WHEN** the user signs out and then opens `/overview`
- **THEN** the app shows the login page and API calls answer 401

### Requirement: Session restored on reload
When the app starts, it SHALL ask the server whether the browser has a valid session and show the user's pages without asking them to sign in again if it does.

#### Scenario: Reload while signed in
- **WHEN** a signed-in user reloads `/investments`
- **THEN** the investments page shows with their name in the top menu

#### Scenario: Signed-out visit
- **WHEN** someone who is not signed in opens `/login`
- **THEN** the login page shows and the browser console shows no failed request

#### Scenario: Expired session
- **WHEN** the session cookie has expired and the user opens `/investments`
- **THEN** the login page shows
