# Proposal

## Why

On a phone every page looks empty after sign-in. The side menu's host element keeps `height: 100%` on small screens even though its desktop column is hidden, so it fills the body and pushes the page content below the first screen (main area starts at y=844 on a 390×844 phone, audit screenshot `mobile-overview.png`). Mio Wealth must work on phones and laptops, so this blocks launch.

## What Changes

- The side menu takes no space on phones: its host is a block only from the `md` breakpoint. The slide-in drawer (already `position: fixed`) keeps working.
- Delete `side-menu.component.css`; its only rule is the one that causes the bug, and the host classes in `app.html` express the same thing per breakpoint.
- The side menu's own code is not production grade, so it is rewritten rather than reused: it marks the current page by substring match on the URL plus a second hand-kept `activeTab` signal, recomputes that several times per item on every change check, and never ends its router subscription. Menu items become router links (`routerLink`, `routerLinkActive`, `aria-current="page"`), which deletes that tracking. The markup and classes stay. This moves the side-menu part of `a11y-basics` here, since the same file is being fixed.
- Check every signed-in page at 360 px and 390 px wide: content visible at the top, no sideways scroll of the page, tables scroll inside their card, dialogs fit the screen with their buttons reachable. Fix only what that check finds, using Tailwind classes on the existing elements.

## Capabilities

### New Capabilities
- `app-shell`: the signed-in layout (header, navigation, content area) on phone, tablet and laptop widths.

### Modified Capabilities
<!-- None. -->

## Impact

- UI only: `app.html`, `side-menu` component and template (router links; delete `isActive`, `selectItem`, `selectTab`, `syncActiveRoute`, `getDesktopIconClass`, the router subscription and `NavItem.tab`/`name`), `DashboardService` (`activeTab`/`setActiveTab` deleted once `show-real-dashboard-data` removes the Settings caller), delete `side-menu.component.css`; small class changes in page templates if the width check finds overflow.
- No API or schema change.

## Out of scope

- Other accessibility work (labels, focus, contrast): `a11y-basics`.
- A bottom tab bar or any new mobile navigation pattern: the existing drawer is enough.
- Page content changes (dead buttons, fake data): `show-real-dashboard-data`.
