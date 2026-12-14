# Design

## Context

Angular 21 standalone components with Tailwind. The side menu keeps its own list of `NavItem`s and works out the active item from `router.url.includes(route)` plus a `DashboardService.activeTab` signal set on clicks and by the top menu. Forms render `<label>` elements next to inputs without `for`. Shared components `modal-dialog` and `confirm-dialog` are reused by every add/edit screen, so fixing them fixes all dialogs.

## Goals / Non-Goals

**Goals:** keyboard and screen reader basics on every existing screen, with less code than today in the menu.

**Non-Goals:** a component library, a full audit, offline mode.

## Decisions

1. **Reuse the router instead of tracking tabs.** Menu items become `<a [routerLink]="item.route" routerLinkActive="…active classes…" ariaCurrentWhenActive="page">`. This deletes `syncActiveRoute`, `selectItem`, `selectTab`, `isActive`, `getDesktopIconClass`, the router event subscription, the `tab` and `name` fields of `NavItem`, and `activeTab`/`setActiveTab` in `DashboardService` (after `show-real-dashboard-data` removes their last other users). The phone drawer's links also call `closeMobileMenu()` on click.
2. **Page titles with the router's `title` route property.** Titles are English strings in `app.routes.ts`, and a one-line `TitleStrategy` is not needed while English is the only language.
3. **Labels:** `for`/`id` on each existing label (no new wrapper component). IDs are unique per form (`investment-name`, `saving-amount`, ...). Error messages are tied with `aria-describedby`.
4. **Dialogs:** extend the shared `modal-dialog` once: `role="dialog"`, `aria-modal="true"`, `aria-labelledby` its title, focus the first field on open, Escape closes, focus returns to the element that opened it. `@angular/cdk` is not a dependency and one dialog component does not justify adding it, so the focus trap is a small keydown handler for Tab inside `modal-dialog`.
5. **Toasts:** the toast container gets `role="status"` and `aria-live="polite"`; error toasts use `role="alert"`.
6. **Manifest:** a static `public/manifest.webmanifest` (name, short name, theme and background colours from the existing theme, `display: standalone`, `start_url: /overview`) and 192 px and 512 px PNG icons made from the existing logo; `index.html` links it and sets `theme-color`.

## Risks / Trade-offs

- `routerLinkActive` matches by URL prefix, which is the behaviour the menu wants; nested routes are not used.
- Manual keyboard checks are needed for dialogs; the automated axe check in `add-e2e-smoke-tests` catches missing labels and names but not focus order.
