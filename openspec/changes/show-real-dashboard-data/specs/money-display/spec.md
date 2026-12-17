# Spec Delta

## Purpose

Defines one way to format money across the app: Indian rupees with Indian digit grouping, so amounts read the same on every page.

## ADDED Requirements

### Requirement: Amounts use rupees with Indian grouping
Every amount in the app SHALL be shown in Indian rupees with the ₹ sign and Indian digit grouping (lakh and crore), formatted the same way on every page.

#### Scenario: Ten lakh
- **WHEN** an amount of 1000000 is shown on any page
- **THEN** it reads ₹10,00,000

#### Scenario: Same value on two pages
- **WHEN** the same amount appears on Overview and Balance
- **THEN** both show identical text

### Requirement: Large amounts stay inside their card
An amount up to the largest value the API accepts SHALL stay within its card or table cell on screens from 360 px wide, wrapping if needed, and SHALL never show scientific notation.

#### Scenario: Crore-sized net worth on a phone
- **WHEN** net worth is ₹1,25,00,00,000 on a 360 px screen
- **THEN** the full amount is visible inside the Net worth card
