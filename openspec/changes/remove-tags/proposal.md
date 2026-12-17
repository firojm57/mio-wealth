# Proposal

## Why

Every investment, saving, debt and cash entry already has a category from its domain, and every summary groups by it. Tags were a second, free-text way to label the same records: a `tag` table per tenant seeded with six investment tags, a `tags` column on five tables, a tag API and a tag picker on four forms. Nothing groups, filters or reports by tag; the only reader is the cash-flow text search. Some seeded tags (High-growth, Speculative, Defensive) read like investment advice, which the product does not give. Firoj decided on Dec 17 to remove tags for launch; they can come back as personal labels if users ask.

## What Changes

- Delete the tenant `tag` table, its seed rows and index, and the `tags` column on `investment`, `saving`, `liability`, `expense` and `cash_transaction`, by editing the tenant `V1` script (no release yet, so no new migration).
- Delete the tag API (`TagController`, `TagService`, `TagRepository`, `Tag`, `vo/tag`) and the `tags` field from every entity, request and response.
- Cash-flow search matches title and remarks.
- Delete the shared `tag-input` component, `TagService`, the tag model, the tag picker on the Investments, Savings, Debt and Cash Flow forms, and the tag chips in their lists and on the Balance page.

## Capabilities

### New Capabilities
- `categories`: records are classified by one category from their domain, with no tags.

### Modified Capabilities
<!-- None. -->

## Impact

- Code: tenant `V1__init_tenant_tables.sql`; five entities and their VOs and services; the four forms, their lists, models and the Balance page.
- API: `/api/v1/tags` is gone; no request or response carries `tags`. A request that still sends `tags` is accepted and the field is ignored.
- Docs: `README.md`, `docs/api-reference.md`, `docs/database-schema.md`, `docs/low-level-design.md`, `docs/high-level-architecture.md`.
- Changes in this PR that mentioned tags (`add-savings`, `add-debt-tracking`, `harden-api-validation`, `fix-investment-summary`, `show-real-dashboard-data`) are updated to match.

## Out of scope

- Personal labels across categories (for example "Goa trip"): add later if users ask for them.
