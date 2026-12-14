# Spec Delta

## Purpose

Defines the accessibility baseline for every Mio Wealth screen, so people using a keyboard, a screen reader, a password manager or a phone home screen can use the app as easily as anyone else.

## ADDED Requirements

### Requirement: Labelled form fields
Every form field SHALL have a programmatically associated label, a suitable input type and an `autocomplete` value where one applies. Validation messages SHALL be associated with their field.

#### Scenario: Screen reader on login
- **WHEN** a screen reader user moves into the user ID field on the login page
- **THEN** the field is announced with its label
- **AND** the password field has `autocomplete="current-password"`

#### Scenario: Amount on a phone
- **WHEN** a user taps an amount field on a phone
- **THEN** the decimal number keyboard opens

### Requirement: Named controls
Every button and link SHALL have an accessible name; icons that only decorate SHALL be hidden from assistive technology.

#### Scenario: Icon-only button
- **WHEN** a screen reader reaches the phone menu button or a row's delete button
- **THEN** it announces what the button does, for example "Open menu" or "Delete Axis Bluechip Fund"

### Requirement: Navigation uses links
Main navigation entries SHALL be links to their routes, and the current page's entry SHALL be marked with `aria-current="page"`.

#### Scenario: Open in new tab
- **WHEN** a user middle-clicks "Investments" in the side menu
- **THEN** the investments page opens in a new tab

#### Scenario: Current page
- **WHEN** the user is on the Cash Flow page
- **THEN** only the Cash Flow menu entry has `aria-current="page"` and the active style

### Requirement: Page titles
Each page SHALL set a distinct browser title naming the page and the app.

#### Scenario: Investments title
- **WHEN** the user opens the investments page
- **THEN** the browser tab reads "Investments · Mio Wealth"

### Requirement: Keyboard-usable dialogs
Dialogs SHALL take focus when opened, keep focus inside while open, close on Escape and return focus to the control that opened them.

#### Scenario: Add investment by keyboard
- **WHEN** a keyboard user opens the add investment dialog, fills it with Tab and closes it with Escape
- **THEN** focus starts in the first field, never leaves the dialog while it is open, and returns to the Add button

### Requirement: Announced messages
Success and error messages SHALL be announced to screen readers without moving focus.

#### Scenario: Saved
- **WHEN** an investment is saved
- **THEN** a screen reader announces the success message

### Requirement: Installable on a phone
The app SHALL provide a web app manifest with its name and icons so it can be added to a phone's home screen.

#### Scenario: Add to home screen
- **WHEN** a user adds the app to an Android or iPhone home screen
- **THEN** it shows the Mio Wealth name and icon and opens the overview
