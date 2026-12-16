# Spec Delta

## Purpose

Defines how the signed-in layout (header, navigation and page content) behaves on phone, tablet and laptop widths so every page is usable on each.

## ADDED Requirements

### Requirement: Page content starts at the top on every screen width
After sign-in, each page's content SHALL start directly below the header on screens from 360 px wide, with no empty area pushed above it by the navigation.

#### Scenario: Overview on a phone
- **WHEN** a signed-in user opens Overview on a 390×844 screen
- **THEN** the page heading and first cards are visible without scrolling

#### Scenario: Laptop layout unchanged
- **WHEN** a signed-in user opens any page on a 1366×820 screen
- **THEN** the navigation shows as a left column beside the page content

### Requirement: Navigation on phones uses the drawer
On screens narrower than 768 px the navigation SHALL be hidden until the user opens the menu, and SHALL then show as a drawer over the page that closes when a page is chosen or the backdrop is tapped.

#### Scenario: Open and choose a page
- **WHEN** a phone user taps the menu button and then Investments
- **THEN** the Investments page opens and the drawer closes

#### Scenario: Dismiss without choosing
- **WHEN** a phone user opens the drawer and taps outside it
- **THEN** the drawer closes and the current page stays

### Requirement: Pages fit the screen width
No signed-in page SHALL scroll sideways as a whole from 360 px wide. Wide tables SHALL scroll inside their own card, and dialogs SHALL fit the screen with all fields and action buttons reachable by vertical scrolling.

#### Scenario: Table on a narrow phone
- **WHEN** a user with several investments opens Investments on a 360 px screen
- **THEN** the page does not scroll sideways and the table scrolls inside its card

#### Scenario: Dialog on a phone
- **WHEN** a phone user opens Add Investment
- **THEN** the dialog fits the screen width and its Save and Cancel buttons can be reached

### Requirement: Navigation marks the current page
The navigation SHALL show exactly one item as current, the one for the page that is open, using links that the browser and screen readers treat as navigation, so the current item is right after a reload, a direct link or the back button.

#### Scenario: Reload on a page
- **WHEN** a signed-in user reloads the browser on Cash Flow
- **THEN** only Cash Flow is shown as the current page in the navigation

#### Scenario: Open in a new tab
- **WHEN** a laptop user middle-clicks Investments in the navigation
- **THEN** Investments opens in a new browser tab
