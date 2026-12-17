# Spec Delta

## Purpose

Defines the rules for creating an account and signing in to Mio Wealth, and the limits that protect accounts from guessing and broken sign-ups.

## ADDED Requirements

### Requirement: Password rule
The server SHALL accept a password only if it has 8 to 72 characters and is not the same as the user ID, whatever client sends it, and the sign-up form SHALL show the same rule.

#### Scenario: Too short
- **WHEN** a client registers with password "1"
- **THEN** the answer is 400 naming `password` and no account is created

#### Scenario: Same as user ID
- **WHEN** a client registers user ID "firoj123" with password "firoj123"
- **THEN** the answer is 400

### Requirement: User ID rule
A user ID SHALL have 4 to 30 characters from letters, digits, dot, underscore and hyphen, SHALL be unique regardless of letter case, and sign-in SHALL match it regardless of letter case.

#### Scenario: Case-only duplicate
- **WHEN** "Firoj" exists and someone registers "firoj"
- **THEN** the answer is 409 and no account is created

#### Scenario: Sign in with different case
- **WHEN** user "Firoj" signs in as "firoj" with the right password
- **THEN** sign-in succeeds

### Requirement: Guessing is limited
After 5 failed sign-ins for one user ID within 15 minutes, further sign-ins for that ID SHALL be refused for 15 minutes. One IP address SHALL be limited to 20 sign-in attempts and 5 sign-up attempts per 15 minutes. A refused attempt SHALL answer 429 with a `Retry-After` header, and no failure message SHALL reveal whether a user ID exists.

#### Scenario: Sixth wrong password
- **WHEN** someone enters a wrong password for "firoj" 5 times and tries again within 15 minutes
- **THEN** the answer is 429, even if the sixth password is right

#### Scenario: Unknown user ID
- **WHEN** someone signs in with a user ID that does not exist
- **THEN** the message is the same as for a wrong password

### Requirement: Registration is all or nothing
Creating an account SHALL either create the login, the user's data schema and the profile together, or leave none of them.

#### Scenario: Schema setup fails
- **WHEN** creating the user's data schema fails during sign-up
- **THEN** the user gets an error, no login row exists, the schema is removed, and the same user ID can sign up again

### Requirement: API documentation is private by default
Swagger UI and the OpenAPI document SHALL be unavailable unless explicitly enabled by configuration, and SHALL be enabled in the local development profile.

#### Scenario: Production default
- **WHEN** the server runs without `API_DOCS_ENABLED`
- **THEN** `/swagger-ui.html` and `/v3/api-docs` answer 404
