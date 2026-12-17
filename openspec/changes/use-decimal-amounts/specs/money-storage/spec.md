# Spec Delta

## Purpose

Defines how amounts, unit prices, quantities and rates are stored and calculated so every total in Mio Wealth is exact to the paisa and fractional units can be recorded.

## ADDED Requirements

### Requirement: Amounts are exact to the paisa
Every stored amount (investment cost and selling price, saving balance, debt outstanding, cash entries) SHALL be stored as a fixed-point decimal with 2 decimal places, and sums SHALL be computed in decimal arithmetic.

#### Scenario: Adding paise
- **WHEN** a user records two debts of ₹0.10 and ₹0.20
- **THEN** total debts are exactly ₹0.30

#### Scenario: Large total
- **WHEN** a user's assets add up to ₹5,00,00,000.55
- **THEN** every API total returns 50000000.55 exactly

### Requirement: Fractional quantities
An investment quantity SHALL accept up to 8 decimal places and be stored and returned without rounding to a whole number.

#### Scenario: Mutual fund units
- **WHEN** a user adds 12.345 units of a mutual fund
- **THEN** the investment is saved and returned with quantity 12.345

### Requirement: Decimal column types
Every money, unit price, quantity and rate column of `investment`, `saving` and `liability` SHALL be a fixed-point `NUMERIC` type with the scale of its meaning: money 2, unit price 4, quantity 8, percentages and rates 2.

#### Scenario: Fresh schema
- **WHEN** a new user signs up
- **THEN** their `investment.buying_price` column is `NUMERIC(15,2)` and `investment.quantity` is `NUMERIC(20,8)`
