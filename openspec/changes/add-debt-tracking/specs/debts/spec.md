# Spec Delta

## Purpose

Defines how a user records their loans and dues (home, vehicle, education and personal loans, credit cards) and how those debts count in what they owe.

## ADDED Requirements

### Requirement: Record debts
A signed-in user SHALL be able to add, edit and delete debts on the Debt page, each with a name, a LIABILITY category, an outstanding amount, an interest rate, and optional remarks and tags.

#### Scenario: Add a home loan
- **WHEN** a user adds "HDFC Home Loan", category Home Loan, ₹35,00,000 at 8.5%
- **THEN** it appears in the Debt list and total debts increases by ₹35,00,000

#### Scenario: Edit the outstanding amount
- **WHEN** a user edits the home loan to ₹34,20,000
- **THEN** the Debt list, total debts and net worth show the new amount

#### Scenario: Delete after closing a loan
- **WHEN** a user deletes a debt and confirms
- **THEN** it disappears and no longer counts in total debts

### Requirement: Debt input is checked
The API SHALL reject a debt whose category is not a LIABILITY category, whose amount is not positive, or whose interest rate is outside 0–100, with a 400 that names the field, and SHALL answer 404 for an unknown debt id.

#### Scenario: Wrong category type
- **WHEN** a client creates a debt with category SALARY
- **THEN** the answer is 400 and nothing is saved

#### Scenario: Unknown debt
- **WHEN** a client calls `PUT /api/v1/balance/liabilities/{id}` with an id that does not exist
- **THEN** the answer is 404

### Requirement: Debts count in what the user owes
Every debt SHALL be included in total debts on Debt, Balance and Overview and subtracted in net worth.

#### Scenario: Same total everywhere
- **WHEN** a user has two debts of ₹1,00,000 and ₹50,000
- **THEN** Debt, Balance and Overview all show total debts of ₹1,50,000

### Requirement: Empty Debt page invites the first entry
When the user has no debts, the Debt page SHALL say so and offer an Add debt action.

#### Scenario: No debts yet
- **WHEN** a new user opens Debt
- **THEN** the page shows ₹0 total, a short message and an Add debt button
