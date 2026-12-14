# Proposal

## Why

The API trusts its input and leaks its internals (audit section 2):

- Malformed JSON, a wrong enum value or a bad date return **500** with parser text and Java class names. Every unexpected error returns `ex.getMessage()` to the client.
- "Not found" returns **400**.
- Bad numbers are silently changed: a negative quantity becomes 1 and a negative unit price is recalculated. Dates in 2099, amounts of 1e308 and a sell date before the buy date are accepted.
- Category type is not checked: a debt can use "Stocks" and an expense can use "Salary".
- Paging accepts any size.
- Text longer than the database column causes a 500.

The UI shows these messages to users, and one of its own messages says "Operating in offline resilient mode", which is not true (audit 3.2). Wrong data saved today stays wrong in every total.

## What Changes

- **One error format, safe messages.** Every API error uses the existing `ErrorResponseVO`:
  - 400 for a validation failure, unreadable JSON, a wrong value type or a bad query parameter, with a message that names the field and says what is wrong;
  - 404 for an unknown id or path;
  - 409 for a conflict;
  - 500 with a fixed message. The detail is logged, never returned.
- **Not found is 404 everywhere:** services throw Spring's `ResponseStatusException(NOT_FOUND)` instead of `IllegalArgumentException`.
- **Input bounds on every request VO:**
  - required text is trimmed and not blank;
  - text lengths match the database columns;
  - money is positive (or zero where zero makes sense) and at most ₹9,99,99,99,99,999.99 with 2 decimals;
  - quantity is positive;
  - percentage change is between −100% and 1,00,000%;
  - interest rate is between 0% and 100%;
  - investment, sale, saving and transaction dates are not in the future;
  - a sale date is not before the purchase date.
- **No silent defaults:** a negative or zero quantity or unit price is rejected. An omitted quantity still defaults to 1, and an omitted unit price is still worked out from cost ÷ quantity.
- **Category type is checked** for investments (INVESTMENT) and cash entries (the entry's type: INCOME, EXPENSE or TRANSFER). Savings and debts get the same check in their own changes.
- **Paging:** page size at most 100. A negative page is treated as the first page.
- **UI messages:** the error toast for "server unreachable" and the other fixed messages are rewritten in plain words. Field messages from the API are shown as they are.

## Capabilities

### New Capabilities
- `api-errors`: the status codes and error body every API endpoint returns.
- `input-validation`: what the API accepts for amounts, quantities, rates, dates, text and categories.

### Modified Capabilities
<!-- None. -->

## Impact

- Server: `GlobalExceptionHandler`; request VOs in `vo/investment`, `vo/cashflow`, `vo/balance`, `vo/category`, `vo/tag`; services that throw not-found (9 places); `FinancialCategoryRepository` (one derived query); `application.yml` (`spring.data.web.pageable.max-page-size`).
- UI: `error.interceptor.ts` messages; forms get the same limits (`max`, `maxlength`) so users see the error before saving.
- Docs: `docs/low-level-design.md` section 5 (error envelope), `docs/api-reference.md` (limits per field).

## Out of scope

- Password and user ID rules, login rate limits: `harden-auth`.
- Sale rules (sell once, gains only): `fix-investment-summary`.
- Sanitising HTML in stored text: Angular escapes all bound text; this change only adds a check that no template uses `innerHTML`.
- Returning 200 instead of 201 when a tag that already exists is "created": harmless, left as is.
