# Design

## Context

`cash_transaction` already uses `NUMERIC(15,2)` with `BigDecimal` and has no rounding issues. The three older tables use `DOUBLE PRECISION`, `Investment.quantity` is `int`, and the services do arithmetic in `double`.

## Goals / Non-Goals

**Goals:** exact sums to the paisa; fractional units; one numeric convention across the server.

**Non-Goals:** multi-currency; changing what the summary means (next change).

## Decisions

- **Reuse the cash-flow convention** (`NUMERIC(15,2)` + `BigDecimal`) for every money column. `NUMERIC(15,2)` holds up to ₹9,99,99,99,99,99,999.99, far above any personal balance; `harden-api-validation` caps input at that range.
- **Precision per meaning:** unit price `NUMERIC(19,4)` (NAVs have 4 decimals), quantity `NUMERIC(20,8)` (crypto has 8), percentages and interest rates `NUMERIC(7,2)`.
- **Edit the column types in the tenant `V1` `CREATE TABLE` statements.** Nothing is released, so there is no data to convert and no `ALTER` script; developers recreate their local database (its `V1` checksum no longer matches).
- **`BigDecimal` end to end in the server**, with `setScale(2, HALF_UP)` only when a derived value (allocation %, return %) is produced. Jackson already writes `BigDecimal` as a JSON number, so the API shape is unchanged apart from precision.
- **No new helper class.** The few divisions use `BigDecimal.divide(x, scale, HALF_UP)` inline; a utility is extracted only if a third copy appears.

## Risks / Trade-offs

- [Local test data is lost when the database is recreated] → acceptable before launch; there are no real users.
- [`BigDecimal` equality is scale-sensitive] → tests compare with `compareTo` / AssertJ `isEqualByComparingTo`.
