# Spec Delta

## Purpose

Defines the signed-in layout's navigation and controls so the user only sees pages and buttons that work.

## ADDED Requirements

### Requirement: Navigation lists only working pages
The navigation and profile menu SHALL list only pages that are built. Addresses of removed or unbuilt pages SHALL open Overview.

#### Scenario: No placeholder pages
- **WHEN** a signed-in user opens the navigation
- **THEN** it shows Overview, Investments, Cash Flow, Debt and Balance, and no "coming soon" page is reachable

#### Scenario: Old bookmark
- **WHEN** a signed-in user opens `/goals`
- **THEN** Overview opens

### Requirement: Every control does something
Every button and link in the app SHALL perform an action, open a page or change what is shown. Controls for features that don't exist SHALL NOT be shown.

#### Scenario: Header
- **WHEN** a signed-in user looks at the header
- **THEN** it shows the menu button on phones, the theme switch and the profile menu, and no notification bell

#### Scenario: Balance page
- **WHEN** a user opens Balance
- **THEN** there is no Export Statement or date button
