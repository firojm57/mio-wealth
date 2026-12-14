# Spec Delta

## Purpose

Defines what the API accepts for amounts, quantities, rates, dates, text, categories and paging, so invalid data is rejected instead of saved or silently changed.

## ADDED Requirements

### Requirement: Amounts are within range
Every money field SHALL be at most 9,999,999,999,999.99 with at most 2 decimal places. Costs, balances, debt amounts and cash entries SHALL be greater than zero, and a sale price SHALL be zero or more.

#### Scenario: Absurd amount
- **WHEN** a client creates a cash entry with amount 1e308
- **THEN** the answer is 400 and nothing is saved

#### Scenario: Negative cost
- **WHEN** a client creates an investment with cost −500
- **THEN** the answer is 400

### Requirement: No silent corrections
The API SHALL reject an invalid quantity or unit price instead of replacing it. An omitted quantity SHALL default to 1, and an omitted unit price SHALL be cost divided by quantity.

#### Scenario: Negative quantity
- **WHEN** a client creates an investment with quantity −3
- **THEN** the answer is 400 and nothing is saved

#### Scenario: Quantity omitted
- **WHEN** a client creates an investment of ₹10,000 without a quantity
- **THEN** it is saved with quantity 1 and unit price ₹10,000

### Requirement: Rates and percentages are within range
An interest rate SHALL be between 0 and 100, and an investment's percentage change SHALL be between −100 and 100000.

#### Scenario: Loss beyond total
- **WHEN** a client sets a percentage change of −150
- **THEN** the answer is 400

### Requirement: Dates make sense
Investment, sale, saving balance and cash entry dates SHALL NOT be in the future, and a sale date SHALL NOT be before the investment date.

#### Scenario: Future investment date
- **WHEN** a client creates an investment dated 2099-01-01
- **THEN** the answer is 400

#### Scenario: Sold before bought
- **WHEN** a client sells an investment bought on 2026-06-01 with a sale date of 2026-05-01
- **THEN** the answer is 400

### Requirement: Text is trimmed and fits
Text fields SHALL be trimmed, required text SHALL NOT be blank after trimming, and text SHALL NOT be longer than its stored column (names 150, remarks and tags 255 characters).

#### Scenario: Blank name
- **WHEN** a client creates a debt named "   "
- **THEN** the answer is 400

#### Scenario: Too long
- **WHEN** a client sends remarks of 300 characters
- **THEN** the answer is 400 naming `remarks`

### Requirement: Category matches what is recorded
An investment SHALL use an INVESTMENT category, and an income, expense or transfer entry SHALL use a category of the same type.

#### Scenario: Expense with an income category
- **WHEN** a client creates an EXPENSE entry with category SALARY
- **THEN** the answer is 400 and nothing is saved

### Requirement: Paging is bounded
List endpoints SHALL return at most 100 items per page, and a negative page number SHALL return the first page.

#### Scenario: Huge page size
- **WHEN** a client asks for `size=100000`
- **THEN** at most 100 items are returned
