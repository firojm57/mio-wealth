# Proposal

## Why

The audit found the app hard to use without a mouse or with a screen reader: form labels are not tied to their inputs (in login, sign-up and every add/edit form), icon-only buttons such as the menu, close and delete buttons have no accessible name, the side menu is made of buttons that call `router.navigate` (so links cannot be opened in a new tab and the current page is not announced), every page has the same browser title "Mio Wealth", and password managers get no `autocomplete` hints. On a phone, the app cannot be added to the home screen with a proper name and icon. These are small fixes, but they decide whether people can use the app comfortably every day.

## What Changes

- Every form field has a label tied to it (`for`/`id`), with the right `type`, `inputmode` and `autocomplete` (for example `username`, `current-password`, `new-password`, `email`, `inputmode="decimal"` for amounts).
- Every icon-only button has an `aria-label`; decorative SVG icons are `aria-hidden`.
- The side menu uses real links (`routerLink`, `routerLinkActive`, `aria-current="page"`), which deletes its hand-written active-tab tracking.
- Each route sets a page title ("Investments · Mio Wealth") through the router's `title` property.
- Dialogs move focus into themselves when opened, close on Escape and return focus when closed; toasts are announced (`role="status"`).
- A web app manifest and icons, so the app can be added to a phone's home screen with its name.

## Capabilities

### New Capabilities
- `accessibility`: the baseline every screen must meet for keyboard, screen reader and phone users.

### Modified Capabilities
<!-- None. -->

## Impact

- UI: `side-menu` (template and component; `isActive`, `selectItem`, `selectTab`, `syncActiveRoute`, `getDesktopIconClass`, the `NavItem.tab` field), `DashboardService` (`activeTab`, `setActiveTab` deleted), `top-menu`, `login`, `signup`, investment, cash-flow, balance, savings and debt forms, `modal-dialog`, `confirm-dialog`, `toast`, `app.routes.ts` (titles), `index.html` (manifest, theme colour), new `public/manifest.webmanifest` and icons, i18n files (labels).
- Tests: component tests for labels and the menu links; an automated axe check in `add-e2e-smoke-tests`.
- Builds on `show-real-dashboard-data`, which removes the Goals and Settings menu entries and the top-menu Settings action that use `setActiveTab` today.

## Out of scope

- A full WCAG 2.2 AA audit and fixing colour contrast across the theme: done once the screens settle after launch.
- Offline support and a service worker: the manifest is only for adding to the home screen.
- Translations beyond English: the i18n keys exist; adding Hindi or other languages is a product decision.
