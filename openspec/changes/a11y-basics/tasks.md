# Tasks

## 1. Page titles

- [x] 1.1 Add `title` to every route in `app.routes.ts`; verify each page's browser title

## 2. Forms and controls

- [x] 2.1 Tie every label to its input (`for`/`id`), add `type`, `inputmode` and `autocomplete`, and `aria-describedby` for errors in login, sign-up and every add/edit form; verify with the browser's accessibility tree on each form
- [x] 2.2 Add `aria-label` to icon-only buttons and `aria-hidden="true"` to decorative SVGs; verify `grep` finds no `<button>` holding only an icon without `aria-label`

## 3. Dialogs and messages

- [x] 3.1 Extend `modal-dialog` (and `confirm-dialog` through it) with dialog role, focus on open, focus trap, Escape to close and focus return; verify by keyboard on the add investment, savings and debt dialogs and with a component test for Escape
- [x] 3.2 Give the toast container `role="status"`/`aria-live="polite"` and error toasts `role="alert"`; verify with a screen reader or the accessibility tree

## 4. Manifest

- [x] 4.1 Add `public/manifest.webmanifest`, 192 and 512 px icons from the logo, and the manifest link and `theme-color` in `index.html`; verify Chrome's Application panel shows no manifest errors and the app can be added to a phone home screen

## 5. Docs

- [x] 5.1 Add an "Accessibility" checklist (labels, names, links, titles, dialogs) to `docs/low-level-design.md` for new screens; verify it matches the spec
