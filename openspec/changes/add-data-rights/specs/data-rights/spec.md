# Spec Delta

## Purpose

Lets every Mio Wealth user correct their profile details, download all their data, and delete their account permanently, as the privacy notice promises.

## ADDED Requirements

### Requirement: Correct profile details
A signed-in user SHALL be able to change their first, middle and last name, e-mail and mobile number. The e-mail SHALL stay unique across users and SHALL also become the address used for password reset.

#### Scenario: New e-mail
- **WHEN** a user changes their e-mail on the Account page
- **THEN** the profile shows the new e-mail and a password reset request for it sends the link there

#### Scenario: E-mail taken
- **WHEN** a user enters an e-mail another account uses
- **THEN** the change is refused with a message that the e-mail is already in use

### Requirement: Download all data
A signed-in user SHALL be able to download one file containing their profile and every investment, saving, debt, cash flow entry, category and tag in their account, in the same format the API uses.

#### Scenario: Export
- **WHEN** a user with 3 investments and 10 cash flow entries selects Download your data
- **THEN** a JSON file downloads containing their profile, the 3 investments and the 10 entries
- **AND** it contains nothing from any other user

### Requirement: Delete account
A signed-in user SHALL be able to delete their account after re-entering their password. Deletion SHALL remove their schema with all its records and their sign-in record, and sign them out.

#### Scenario: Delete
- **WHEN** a user confirms deletion with the correct password
- **THEN** they are signed out, signing in with the same details fails, and their schema no longer exists

#### Scenario: Wrong password
- **WHEN** a user confirms deletion with a wrong password
- **THEN** nothing is deleted and the dialog says the password is wrong

#### Scenario: Same user ID later
- **WHEN** someone signs up with the deleted account's user ID
- **THEN** a new, empty account is created
