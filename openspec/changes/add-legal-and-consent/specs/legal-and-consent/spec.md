# Spec Delta

## Purpose

Defines the privacy notice and terms of use Mio Wealth shows, and the consent a person gives at sign-up, so users know what happens to their data and that the app gives no investment advice before they share anything.

## ADDED Requirements

### Requirement: Public privacy notice and terms
The app SHALL serve a privacy notice at `/privacy` and terms of use at `/terms`, readable without signing in and linked from the login page, the sign-up page and the signed-in navigation. Each SHALL show the version date of its text.

#### Scenario: Reading before sign-up
- **WHEN** a visitor opens the sign-up page and follows the Privacy notice link
- **THEN** the privacy notice shows without asking them to sign in

### Requirement: Privacy notice content
The privacy notice SHALL state, in plain language, the personal data collected and why, that it is stored in India and not sold or shared, how long it is kept, and that only strictly necessary cookies are used.

#### Scenario: What is collected
- **WHEN** a user reads the privacy notice
- **THEN** they find each item collected at sign-up and the records they enter, with the purpose of each

### Requirement: Rights and grievances in the notice
The privacy notice SHALL explain the user's rights to access, correct and erase their data, withdraw consent and nominate someone, give the grievance contact, and mention the right to complain to the Data Protection Board of India.

#### Scenario: Wanting data removed
- **WHEN** a user reads how to have their data erased
- **THEN** the notice tells them how to delete their account and whom to contact

### Requirement: Terms state no advice
The terms of use SHALL state that the service is free, gives no investment advice and is not registered with SEBI.

#### Scenario: Advice question
- **WHEN** a user reads the terms
- **THEN** they find that Mio Wealth does not recommend investments and is not a SEBI-registered adviser

### Requirement: Consent at sign-up
Creating an account SHALL require the person to tick an unticked box agreeing to the terms and confirming they have read the privacy notice. The server SHALL reject a registration without that agreement and SHALL record when it was given and for which text version.

#### Scenario: Box not ticked
- **WHEN** someone submits the sign-up form without ticking the box
- **THEN** no account is created and the form says the terms must be accepted

#### Scenario: API without consent
- **WHEN** `POST /api/v1/auth/register` is sent without `"consent": true`
- **THEN** the answer is 400 and no account or schema is created

#### Scenario: Consent recorded
- **WHEN** someone signs up with the box ticked
- **THEN** their account row holds the sign-up time as consent time and the current text version

### Requirement: No-advice reminder in the app
Every signed-in page SHALL show a short note that Mio Wealth does not give investment advice.

#### Scenario: Overview
- **WHEN** a signed-in user opens the overview
- **THEN** the note is visible in the navigation area
