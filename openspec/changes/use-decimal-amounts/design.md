# Design

## Context

`cash_transaction` already uses `NUMERIC(15,2)` with `BigDecimal` and has no rounding issues. The three older tables use `DOUBLE PRECISION`, `Investment.quantity` is `int`, and the services do arithmetic in `double`.

## Goals / Non-Goals

**Goals:** exact sums to the paisa; fractional units; one numeric convention across the server.

**Non-Goals:** multi-currency; changing what the summary means (next change).

## Decisions

- **Reuse the cash-flow convention** (`NUMERIC(15,2)` + `BigDecimal`) for every money column. `NUMERIC(15,2)` holds up to ₹9,99,99,99,99,99,999.99, far above any personal balance; `harden-api-validation` caps input at that range.
- **Precision per meaning:** unit price `NUMERIC(19,4)` (NAVs have 4 decimals), quantity `NUMERIC(20,8)` (crypto has 8), percentages and interest rates `NUMERIC(7,2)`.
- **One new tenant migration, never edit `V1`.** `ALTER TABLE … ALTER COLUMN … TYPE NUMERIC(p,s) USING round(col::numeric, s)`. It runs per tenant through the existing `TenantProvisioningService` path, so new and existing tenants converge.
- **`BigDecimal` end to end in the server**, with `setScale(2, HALF_UP)` only when a derived value (allocation %, return %) is produced. Jackson already writes `BigDecimal` as a JSON number, so the API shape is unchanged apart from precision.
- **No new helper class.** The few divisions use `BigDecimal.divide(x, scale, HALF_UP)` inline; a utility is extracted only if a third copy appears.

## Risks / Trade-offs

- [Migration rewrites three tables per tenant] → tables are small (personal data); the migration runs once per tenant at startup.
- [A stored double like 0.1+0.2 becomes 0.30] → that is the intended correction; values are rounded to the column scale.
- [`BigDecimal` equality is scale-sensitive] → tests compare with `compareTo` / AssertJ `isEqualByComparingTo`.
