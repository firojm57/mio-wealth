# Spec Delta

## Purpose

Defines how records are classified: by one category from their domain, with no free-text tags.

## ADDED Requirements

### Requirement: Records are classified by category only
Each investment, saving, debt and cash entry SHALL be classified by exactly one category from its domain, and the app SHALL NOT store, accept or show tags.

#### Scenario: New tenant schema
- **WHEN** a new user's schema is created
- **THEN** it has no `tag` table and no `tags` column

#### Scenario: Old client still sends tags
- **WHEN** a client saves a cash entry with a `tags` field
- **THEN** the entry is saved, the field is ignored and the response has no `tags`

#### Scenario: Forms and lists
- **WHEN** the user opens the Investments, Savings, Debt or Cash Flow form or list
- **THEN** there is no tag picker or tag chip, and the category is the only classification shown
