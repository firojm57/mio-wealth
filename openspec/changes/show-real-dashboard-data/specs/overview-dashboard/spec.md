# Spec Delta

## Purpose

Defines what the Overview page shows, where each number comes from, and what it shows when the user has not entered data yet, so every figure on it is the user's own.

## ADDED Requirements

### Requirement: Overview shows only the user's own figures
Every amount, percentage, bar and list on the Overview SHALL be computed from data the signed-in user entered (investments, savings, debts, income, expenses, transfers). The page SHALL NOT contain fixed sample values, fixed month labels or decorative charts.

#### Scenario: New user with no data
- **WHEN** a user who has entered nothing opens Overview
- **THEN** net worth, total assets and total debts show ₹0 and no chart, list or percentage shows invented values

#### Scenario: Figures follow the user's entries
- **WHEN** a user adds an expense of ₹2,500 dated today and opens Overview
- **THEN** this month's spending, the current month's bar and Recent activity include it

### Requirement: Overview headline figures
The Overview SHALL show net worth, total assets with the split between investments and savings, total debts, and investment return, using the same values as the Balance and Investments pages.

#### Scenario: Net worth matches Balance
- **WHEN** a user compares net worth on Overview and on Balance
- **THEN** both show the same amount

#### Scenario: Asset split
- **WHEN** a user has ₹3,00,000 in investments and ₹1,00,000 in savings
- **THEN** total assets shows ₹4,00,000 with "Investments ₹3,00,000 · Savings ₹1,00,000" under it

### Requirement: Monthly income and spending
The Overview SHALL show income and spending for each of the last 6 calendar months ending with the current month, labelled with real month names, and for the current month the income, spending, amount saved (income minus spending) and savings rate.

#### Scenario: Month without entries
- **WHEN** a user has no entries in one of the last 6 months
- **THEN** that month is shown with empty bars and ₹0

#### Scenario: Amount saved this month
- **WHEN** this month's income is ₹80,000 and spending is ₹50,000
- **THEN** the Overview shows ₹30,000 saved and a 37.5% savings rate

### Requirement: Where the money is
The Overview SHALL show the user's assets grouped by category (for example Stocks, Mutual Funds, PPF, FD) with each group's amount and share of total assets. The balance summary API SHALL return these groups so a client does not need to download every holding.

#### Scenario: Two categories
- **WHEN** a user owns ₹75,000 in Mutual Funds and ₹25,000 in an FD
- **THEN** the card lists Mutual Funds 75% and FD 25% with their amounts

### Requirement: Spending by category this month
The Overview SHALL show the current month's expenses grouped by category, largest first, with each category's amount and share of the month's spending. The cash-flow summary API SHALL return these groups for the requested period.

#### Scenario: Category totals
- **WHEN** this month has ₹6,000 of Groceries and ₹4,000 of Fuel expenses
- **THEN** the card lists Groceries ₹6,000 (60%) then Fuel ₹4,000 (40%)

#### Scenario: Summary API
- **WHEN** a client calls `GET /api/v1/cash-flow/summary?year=2026&month=12`
- **THEN** the response includes `expenseByCategory` with code, name and amount per expense category in December 2026, and a single `totalTransfer`

### Requirement: Recent activity
The Overview SHALL list the user's 5 most recent income, expense and transfer entries, newest first, with title, date, category and signed amount.

#### Scenario: Latest entries
- **WHEN** a user has 8 entries
- **THEN** Recent activity shows the 5 with the latest dates

### Requirement: Empty states point to the next step
Each Overview card without data SHALL say what is missing and link to the page where the user adds it.

#### Scenario: No investments or savings
- **WHEN** a user with no assets opens Overview
- **THEN** "Where your money is" says nothing is added yet and links to Investments
