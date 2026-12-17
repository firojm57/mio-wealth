# Proposal

## Why

Investments, savings and debts store money as `DOUBLE PRECISION` / `double`, while cash flow uses `NUMERIC(15,2)` / `BigDecimal` (audit 1.6). Binary floating point cannot hold most rupee-and-paise values exactly, so totals drift by paise and summaries round in `double`, which already overflowed to ₹92,233,720,368,547 and 1E+308 in the audit. Investment quantity is an `INT`, so mutual fund units (12.345), gold grams or crypto cannot be recorded, and the backend silently turns them into 1. A wealth tracker has to add up exactly.

## What Changes

- **BREAKING (schema)**: the tenant `V1` script declares money columns of `investment`, `saving` and `liability` as `NUMERIC(15,2)`, `investment.unit_price` as `NUMERIC(19,4)`, `investment.quantity` as `NUMERIC(20,8)`, and percentage/rate columns as `NUMERIC(7,2)`. Before the first release `V1` is edited directly (rule from `harden-secrets-and-config`), so local databases are recreated rather than converted.
- Entities, request and response VOs and service arithmetic for investments, savings, debts and balance use `BigDecimal`; rounding uses `RoundingMode.HALF_UP` at the scale of the column. `Math.round`-based `round2` is deleted.
- The API keeps returning plain JSON numbers (no strings, no currency symbols); fractional quantities are accepted and returned.
- The UI quantity input accepts decimals (step `any`).

## Capabilities

### New Capabilities
- `money-storage`: how amounts, unit prices, quantities and rates are stored and calculated so totals are exact.

### Modified Capabilities
<!-- None. -->

## Impact

- Tenant `V1` script (`CREATE TABLE` column types); local databases are recreated after this change.
- Server: `Investment`, `Saving`, `Liability` entities; `vo/investment/*`, `vo/balance/*`; `InvestmentServiceImpl`, `AssetServiceImpl`, `LiabilityServiceImpl`, `PortfolioServiceImpl`.
- UI: quantity input in the investment form; models keep `number`.
- Docs: `docs/database-schema.md` column types.

## Out of scope

- The unused `expense` table and `public.financial_category`: deleted by `cleanup-dead-code`, not converted.
- Correcting what the investment summary calculates: `fix-investment-summary` (it builds on this change).
- Currencies other than INR.
