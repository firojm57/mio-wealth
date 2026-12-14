# Tasks

## 1. Schema

- [ ] 1.1 Add the next tenant migration converting `investment` (`buying_price`, `selling_price` → `NUMERIC(15,2)`; `unit_price` → `NUMERIC(19,4)`; `quantity` → `NUMERIC(20,8)`; `percent_change` → `NUMERIC(7,2)`), `saving.amount` → `NUMERIC(15,2)`, `liability` (`amount` → `NUMERIC(15,2)`, `interest_rate` → `NUMERIC(7,2)`) with `USING round(col::numeric, scale)`; verify on a tenant seeded with the old types that values survive

## 2. Server code

- [ ] 2.1 Change `Investment`, `Saving`, `Liability` fields to `BigDecimal`; verify the app starts with Hibernate validating nothing (`ddl-auto: none`) and the repository tests pass
- [ ] 2.2 Change the investment and balance VOs to `BigDecimal` (quantity included); verify JSON still has plain numbers
- [ ] 2.3 Convert arithmetic in `InvestmentServiceImpl`, `AssetServiceImpl`, `LiabilityServiceImpl`, `PortfolioServiceImpl` to `BigDecimal`; delete `round2`; verify unit tests for sums with paise (0.10 + 0.20 = 0.30)

## 3. UI

- [ ] 3.1 Let the investment quantity input accept decimals (`step="any"`, `min` > 0); verify 12.345 units save and display

## 4. Tests and docs

- [ ] 4.1 Add service tests: fractional quantity round-trip; large total without overflow; verify `./mvnw test` passes
- [ ] 4.2 Update column types for `investment`, `saving`, `liability` in `docs/database-schema.md`; verify they match the migration
