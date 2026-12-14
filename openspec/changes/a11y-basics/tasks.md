# Tasks

## 1. Navigation and titles

- [ ] 1.1 Rewrite the side menu with `routerLink`, `routerLinkActive` and `ariaCurrentWhenActive`; delete the active-tab methods, the router subscription, `NavItem.tab`/`name` and `DashboardService.activeTab`/`setActiveTab`; verify a component test for `aria-current` and that middle-click opens a new tab
- [ ] 1.2 Add `title` to every route in `app.routes.ts`; verify each page's browser title

## 2. Forms and controls

- [ ] 2.1 Tie every label to its input (`for`/`id`), add `type`, `inputmode` and `autocomplete`, and `aria-describedby` for errors in login, sign-up and every add/edit form; verify with the browser's accessibility tree on each form
- [ ] 2.2 Add `aria-label` to icon-only buttons and `aria-hidden="true"` to decorative SVGs; verify `grep` finds no `<button>` holding only an icon without `aria-label`

## 3. Dialogs and messages

- [ ] 3.1 Extend `modal-dialog` (and `confirm-dialog` through it) with dialog role, focus on open, focus trap, Escape to close and focus return; verify by keyboard on the add investment, savings and debt dialogs and with a component test for Escape
- [ ] 3.2 Give the toast container `role="status"`/`aria-live="polite"` and error toasts `role="alert"`; verify with a screen reader or the accessibility tree

## 4. Manifest

- [ ] 4.1 Add `public/manifest.webmanifest`, 192 and 512 px icons from the logo, and the manifest link and `theme-color` in `index.html`; verify Chrome's Application panel shows no manifest errors and the app can be added to a phone home screen

## 5. Docs

- [ ] 5.1 Add an "Accessibility" checklist (labels, names, links, titles, dialogs) to `docs/low-level-design.md` for new screens; verify it matches the spec
