# Spec Delta

## Purpose

Defines the status codes and error body every Mio Wealth API endpoint returns, so clients can act on errors and no internal detail reaches users.

## ADDED Requirements

### Requirement: One error body
Every API error response SHALL use one JSON body with timestamp, status, error, message and path, where message is a sentence a user can act on.

#### Scenario: Validation error body
- **WHEN** a client creates an investment without a name
- **THEN** the answer is 400 and the message names `assetName`

### Requirement: Status codes match the cause
The API SHALL answer 400 for invalid input (failed validation, unreadable JSON, a value of the wrong type or an unknown enum value, in the body or a query parameter), 404 for an unknown id or API path, 409 for a conflicting change, and 500 only for unexpected failures.

#### Scenario: Malformed JSON
- **WHEN** a client posts `{"amount": }` to create a cash entry
- **THEN** the answer is 400

#### Scenario: Unknown enum value
- **WHEN** a client calls `GET /api/v1/cash-flow/transactions?type=GIFT`
- **THEN** the answer is 400 naming the `type` parameter

#### Scenario: Unknown id
- **WHEN** a client calls `GET /api/v1/investments/{id}` with an id that does not exist
- **THEN** the answer is 404

### Requirement: No internal detail in responses
Error responses SHALL NOT contain stack traces, exception class names, SQL, parser messages or file paths. An unexpected failure SHALL return a fixed message, and the detail SHALL be written to the server log.

#### Scenario: Unexpected failure
- **WHEN** a database error happens while saving an entry
- **THEN** the answer is 500 with the message "Something went wrong. Please try again." and the server log has the exception

### Requirement: The UI explains errors in plain words
The UI SHALL show the API's message for 400, 404 and 409 errors, and plain fixed messages when the server cannot be reached or fails, without claiming any offline mode.

#### Scenario: Server down
- **WHEN** the UI cannot reach the server
- **THEN** the toast says Mio Wealth can't be reached and to check the connection and try again
