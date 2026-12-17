# Tasks

## 1. Layout fix

- [x] 1.1 In `app.html` change the `<app-side-menu>` host classes to `contents md:block md:w-24 xl:w-28 md:h-full flex-shrink-0 md:z-auto`; verify at 390×844 that `<main>` starts below the header
- [x] 1.2 Delete `side-menu.component.css` and the `styleUrl` in `side-menu.component.ts`; verify `ng build` passes and the desktop column still fills the height at 1366×820
- [x] 1.3 Rewrite the side menu items as `<a [routerLink] routerLinkActive ariaCurrentWhenActive="page">` (drawer links also close the drawer); delete `isActive`, `selectItem`, `selectTab`, `syncActiveRoute`, `getDesktopIconClass`, the router subscription, `NavItem.tab`/`name` and, once nothing else calls them, `DashboardService.activeTab`/`setActiveTab`; verify a component test that only the current page's link has `aria-current="page"`, also after a reload on `/cash-flow`
- [x] 1.4 Verify the phone drawer opens from the menu button, closes on backdrop tap and after choosing a page

## 2. Width check

- [x] 2.1 Visit Overview, Investments, Cash Flow, Debt and Balance at 360×740 and 390×844 with a Playwright script; record any route where `scrollWidth > innerWidth` or `<main>` starts below the first screen
- [x] 2.2 Fix each finding with Tailwind classes, in the shared `data-table` or `modal-dialog` when the cause is there; verify the script passes for every route
- [x] 2.3 Open each add/edit dialog at 390×844; verify fields and buttons are reachable

## 3. Tests and docs

- [x] 3.1 Update `side-menu.component.spec.ts` for the router links and removed methods; verify `npm test` passes
- [x] 3.2 Confirm no `docs/` page describes the signed-in layout (none does today), so no doc update is needed; verify with `grep -ri "side menu\|sidebar" docs/`
