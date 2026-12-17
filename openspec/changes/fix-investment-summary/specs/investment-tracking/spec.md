# Spec Delta

## Purpose

Defines how investment holdings are valued, how a sale is recorded, and what the investment summary reports, so every figure can be checked by hand.

## ADDED Requirements

### Requirement: Held investments are valued at current value
A held investment's current value SHALL be its cost multiplied by (1 + its percentage change ÷ 100). Net worth, total assets and the investments split SHALL use current value for held investments and SHALL exclude sold ones.

#### Scenario: Gain on paper
- **WHEN** a user holds an investment bought for ₹1,00,000 with a +20% change
- **THEN** its current value is ₹1,20,000 and total assets include ₹1,20,000 for it

#### Scenario: Sold holding leaves assets
- **WHEN** a user sells a holding
- **THEN** it no longer counts in total assets

### Requirement: Investment summary figures
The investment summary SHALL report: invested (cost of held holdings), current value (sum of held current values), unrealized gain and %, realized gain and % (sale proceeds minus cost of sold holdings), and total return and % (unrealized plus realized, over the cost of all holdings).

#### Scenario: Held and sold mix
- **WHEN** a user holds A (cost ₹1,00,000, +10%) and sold B (cost ₹50,000) for ₹60,000
- **THEN** invested is ₹1,00,000, current value ₹1,10,000, unrealized gain ₹10,000 (10%), realized gain ₹10,000 (20%), total return ₹20,000 (13.33%)

#### Scenario: No investments
- **WHEN** a user has no investments
- **THEN** every summary figure is 0

### Requirement: Selling records the outcome once
Marking a held investment as sold SHALL store the sale price and date and, only when the sale price is above cost, add one Capital Gains income entry for the gain. A loss SHALL NOT create an income entry. The sale and its entry SHALL both be saved or neither.

#### Scenario: Sale at a gain
- **WHEN** a user sells a holding bought for ₹40,000 at ₹50,000
- **THEN** the holding is sold and one ₹10,000 Capital Gains income entry is added on the sale date

#### Scenario: Sale at a loss
- **WHEN** a user sells a holding bought for ₹40,000 at ₹30,000
- **THEN** the holding is sold, realized gain shows −₹10,000 and no income entry is added

#### Scenario: Entry cannot be saved
- **WHEN** saving the income entry fails during a sale
- **THEN** the sale is not saved and the user sees an error

### Requirement: A holding is sold once, through the sell action
Only the sell action SHALL change a holding to sold. Selling a holding that is already sold SHALL be rejected with 409, and editing a holding SHALL NOT change its sold state or sale details.

#### Scenario: Sell twice
- **WHEN** a client marks an already sold investment as sold
- **THEN** the answer is 409 and no second income entry is added

#### Scenario: Edit a holding
- **WHEN** a user edits a held investment's name and cost
- **THEN** it stays held and no income entry is added

### Requirement: Holdings response is lean
Each holding returned by the investments API SHALL carry one sold flag, its cost, its current value while held, and one gain with its percentage (unrealized while held, realized once sold), with no duplicate, alias or constant fields.

#### Scenario: Held holding
- **WHEN** a client lists holdings and one cost ₹10,000 with a +20% change
- **THEN** that holding shows sold false, current value ₹12,000, gain ₹2,000 and gain 20%

#### Scenario: Sold holding
- **WHEN** a holding that cost ₹10,000 was sold for ₹9,000
- **THEN** it shows sold true, selling price ₹9,000, gain −₹1,000 and gain −10%
