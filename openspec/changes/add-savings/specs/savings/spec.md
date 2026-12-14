# Spec Delta

## Purpose

Defines how a user records saving accounts (EPF, PPF, SSY, NPS, FD, RD, savings account, cash) and how Mio Wealth shows what they have saved, using only the user's own data.

## ADDED Requirements

### Requirement: Record saving accounts
A signed-in user SHALL be able to add, edit and delete saving accounts, each with a name, a SAVING category, a current balance and the date of that balance, and optionally an interest rate, a maturity date, remarks and tags.

#### Scenario: Add a PPF
- **WHEN** a user adds "SBI PPF", category PPF, balance ₹4,50,000 as of today
- **THEN** it appears in the Savings list and total savings increases by ₹4,50,000

#### Scenario: Update a balance
- **WHEN** a user edits "SBI PPF" to ₹5,00,000
- **THEN** the list, total savings, total assets and net worth show the new balance

#### Scenario: Delete
- **WHEN** a user deletes a saving account and confirms
- **THEN** it disappears and no longer counts in total assets

### Requirement: Saving input is checked
The API SHALL reject a saving account whose category is not a SAVING category, whose name is missing, whose balance is negative, whose interest rate is outside 0–100, or whose balance date is in the future, with a 400 that names the field.

#### Scenario: Wrong category type
- **WHEN** a client creates a saving with category STOCKS
- **THEN** the answer is 400 and nothing is saved

#### Scenario: Unknown saving
- **WHEN** a client updates a saving id that does not exist
- **THEN** the answer is 404

### Requirement: Savings count in what the user owns
Every saving account balance SHALL be included in total assets, net worth and the Overview's asset breakdown under its category.

#### Scenario: Net worth with savings
- **WHEN** a user has ₹2,00,000 in investments, ₹3,00,000 in savings and ₹1,00,000 of debts
- **THEN** net worth is ₹4,00,000

### Requirement: Show what was saved this month
The Savings page SHALL show the total of all saving accounts and the amount saved this month, worked out as this month's income minus this month's spending from the user's cash-flow entries.

#### Scenario: Saved this month
- **WHEN** this month's income is ₹90,000 and spending is ₹60,000
- **THEN** the Savings page shows ₹30,000 saved this month

#### Scenario: No cash-flow entries
- **WHEN** a user has no income or spending this month
- **THEN** saved this month shows ₹0 with a link to Cash Flow

### Requirement: Account numbers are not stored
Saving accounts SHALL NOT store bank or scheme account numbers.

#### Scenario: Request with an account number
- **WHEN** a client sends an `accountNumber` field when creating a saving
- **THEN** the field is ignored and not stored
