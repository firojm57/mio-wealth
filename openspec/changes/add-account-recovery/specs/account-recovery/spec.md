# Spec Delta

## Purpose

Defines how a user who forgot their password regains access to Mio Wealth by e-mail, and how the reset link and existing sessions are protected.

## ADDED Requirements

### Requirement: Request a reset link
A visitor SHALL be able to request a password reset by e-mail address from the login page. The response SHALL be the same whether or not an account has that e-mail. When an account has it, the server SHALL send that address a reset link that works once and expires after 30 minutes.

#### Scenario: Known e-mail
- **WHEN** a user enters the e-mail they signed up with
- **THEN** they see "If an account uses this e-mail, we've sent a reset link" and receive an e-mail with a link

#### Scenario: Unknown e-mail
- **WHEN** someone enters an e-mail no account uses
- **THEN** they see the same message and no e-mail is sent

#### Scenario: Too many requests
- **WHEN** more than 3 resets are requested for one e-mail within an hour
- **THEN** no further e-mail is sent that hour

### Requirement: Reset with the link
Opening a valid link SHALL let the user set a new password that meets the sign-up password rule. After a successful reset the link and any other open reset links for that account SHALL stop working, and the user SHALL be able to sign in with the new password only.

#### Scenario: Successful reset
- **WHEN** a user opens a valid link and sets a new valid password
- **THEN** they can sign in with the new password and not with the old one

#### Scenario: Used or expired link
- **WHEN** someone opens a link that was already used or is older than 30 minutes
- **THEN** they see "This link is invalid or has expired" and can request a new one

### Requirement: A reset ends other sessions
After a password reset, every session token issued before the reset SHALL be refused.

#### Scenario: Old device
- **WHEN** a user resets their password while still signed in on another device
- **THEN** the other device's next request is refused and it shows the sign-in page

### Requirement: E-mail identifies one account
Each account's e-mail SHALL be stored with the login, unique regardless of letter case. Sign-up SHALL refuse an e-mail another account already uses.

#### Scenario: Second account with the same e-mail
- **WHEN** someone signs up with an e-mail that another account uses
- **THEN** the answer is 409 and no account is created

### Requirement: Reset links are stored safely
The server SHALL store only a hash of each reset link's secret, never the secret itself, and SHALL NOT log the link outside the local development profile.

#### Scenario: Database read
- **WHEN** someone reads the stored reset data in `user_login`
- **THEN** they cannot build a working reset link from it
