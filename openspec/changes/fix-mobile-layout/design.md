# Design

## Context

`app.html` lays out the signed-in app as a column on phones and a row from `md`. `<app-side-menu>` holds two things: a desktop column (`hidden md:flex`) and a phone drawer (`fixed inset-0`). The host has `w-full md:w-24 xl:w-28 md:h-full`, and `side-menu.component.css` adds `:host { display: block; height: 100% }`. On a phone the host is an empty full-height block, so `<main>` starts one screen down.

## Goals / Non-Goals

**Goals:** content visible at the top of every signed-in page from 360 px up; keep the existing drawer; the menu marks exactly the current page.

**Non-Goals:** redesigning navigation; new breakpoints.

## Decisions

- **Reuse the existing host classes; delete the CSS file.** The host becomes `contents md:block md:w-24 xl:w-28 md:h-full flex-shrink-0`. On phones the host generates no box, so it takes no space, and the drawer inside it still renders as a fixed overlay. `hidden` was considered and rejected because it would hide the drawer too. No new component or service.
- **Reuse an existing component only if it is production grade.** Checked Dec 16:
  - Side menu: not production grade. `isActive` matches with `url.includes(route)` and also trusts a separate `DashboardService.activeTab` signal, so two items can look active; it runs several times per item on every change check; the router subscription is never ended. Rewrite its logic with the router's own `routerLink`, `routerLinkActive` and `ariaCurrentWhenActive="page"` on `<a>` elements; drawer links also call `closeMobileMenu()`. Keep the template's markup and classes, which are fine. Delete `syncActiveRoute`, `selectItem`, `selectTab`, `isActive`, `getDesktopIconClass`, the subscription and `NavItem.tab`/`name`.
  - `data-table`: fit for reuse. It already scrolls its table inside the card (`overflow-x-auto`) and every list page uses it; its `currencyCode` input is deleted by `show-real-dashboard-data`.
  - `modal-dialog`: fit for reuse for layout. It has `role="dialog"`, `aria-modal` and Escape to close; focus handling stays with `a11y-basics`.
- **Fix width issues where they are found, with Tailwind classes** (`min-w-0`, `flex-wrap`, `overflow-x-auto`, `max-w-full`). The shared `data-table` already wraps its table in `overflow-x-auto` and `modal-dialog` already uses `p-4` and `max-h-[90vh]`; extend those two shared components rather than patching each page.
- **Verify in a real browser** with a short Playwright check at 360×740 and 390×844 that asserts `<main>`'s top is inside the first screen and `document.documentElement.scrollWidth <= innerWidth` on each signed-in route. The check is kept as a test in `add-e2e-smoke-tests`; until then it is run by hand.

## Risks / Trade-offs

- [`display: contents` removes the host from the accessibility tree as a box] → the host has no role or label; its children keep theirs.
