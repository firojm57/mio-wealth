# REST API Specification & Contract Reference

This document provides the authoritative API specification for all REST endpoints exposed by the **Mio Wealth** backend server. All payloads adhere to Clean Code principles: zero UI formatting (no currency symbols or artificial display strings) and strictly typed raw numeric and UUID values with automatic tenant schema routing.

---

## 1. Authentication Endpoints

Signing in sets the HttpOnly `mio_session` cookie; every other `/api` call needs it, and every `POST`, `PUT`, `PATCH` or `DELETE` also needs `X-XSRF-TOKEN` equal to the `XSRF-TOKEN` cookie (403 otherwise). Browsers do both by themselves. With curl, keep a cookie jar:

```bash
curl -s -c jar -b jar localhost:8080/api/v1/users/profile -o /dev/null   # 204 signed out; sets the XSRF-TOKEN cookie
X=$(awk '$6=="XSRF-TOKEN"{print $7}' jar)
curl -s -c jar -b jar -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' \
     -d '{"userId":"alex_smith","password":"SecurePassword123!"}' localhost:8080/api/v1/auth/login
curl -s -b jar localhost:8080/api/v1/investments
```

### 1.1 User Self-Registration
Creates the user's own tenant schema (Flyway), seeds the profile, then saves the login. If any step fails the schema is dropped, so no half-made account remains.

* **Method**: `POST`
* **Path**: `/api/v1/auth/register`
* **Authentication**: None (`Public`)
* **Consumes**: `application/json`
* **Produces**: `application/json`

#### Request Body ([`UserRegisterVO`](../server/src/main/java/com/greenboard/investman/vo/auth/UserRegisterVO.java)):
```json
{
  "userId": "alex_smith",
  "password": "SecurePassword123!",
  "firstName": "Alex",
  "middleName": "J",
  "lastName": "Smith",
  "email": "alex.smith@example.com",
  "mobile": "+91 98765 43210",
  "consent": true
}
```

| Field | Type | Required | Validation Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `userId` | `String` | Yes | 4 to 30 letters, digits, `.`, `_`, `-` | Login ID; unique whatever the letter case. |
| `password` | `String` | Yes | 8 to 72 characters, not the same as `userId` | Stored as a BCrypt hash; never trimmed. |
| `firstName` | `String` | Yes | up to 100 characters | Given name. |
| `middleName`| `String` | No | up to 100 characters | Middle name. |
| `lastName` | `String` | Yes | up to 100 characters | Surname. |
| `email` | `String` | Yes | valid e-mail, up to 150 characters | E-mail address. |
| `mobile` | `String` | No | up to 30 characters | Phone number. |
| `consent` | `boolean` | Yes | must be `true` | The user accepted the terms and read the privacy notice; the time and `app.legal.version` are stored. |

#### Responses:
* **HTTP 201 Created**:
  ```json
  {
    "status": "Success",
    "message": null
  }
  ```
* **HTTP 400 Bad Request**: a rule fails, e.g. `"password: must be 8 to 72 characters"` or `"consent: you must accept the terms to create an account"`; nothing is created.
* **HTTP 409 Conflict**: `"That user ID is already taken."` or `"That e-mail is already used by another account."` (letter case ignored for both).
* **HTTP 429 Too Many Requests**: more than 5 sign-ups from one IP address in 15 minutes; see `Retry-After`.

---

### 1.2 User Sign In
Validates user credentials against `public.user_login` and sets a signed 24-hour JWT, holding the user identity and `tenant` schema claim, in the `mio_session` cookie (`HttpOnly; Secure; SameSite=Strict; Path=/api`). The token is never in the body.

* **Method**: `POST`
* **Path**: `/api/v1/auth/login`
* **Authentication**: None (`Public`)
* **Consumes**: `application/json`
* **Produces**: `application/json`

#### Request Body ([`AuthRequestVO`](../server/src/main/java/com/greenboard/investman/vo/auth/AuthRequestVO.java)):
```json
{
  "userId": "alex_smith",
  "password": "SecurePassword123!"
}
```

#### Responses:
* **HTTP 200 OK**, with `Set-Cookie: mio_session=<JWT>; Path=/api; Max-Age=86400; HttpOnly; Secure; SameSite=Strict`:
  ```json
  {
    "userId": "alex_smith",
    "userProfile": {
      "firstName": "Alex",
      "middleName": "J",
      "lastName": "Smith",
      "email": "alex.smith@example.com",
      "mobile": "+1-555-0199"
    }
  }
  ```
* **HTTP 401 Unauthorized**: `"Invalid user ID or password."`, the same for an unknown user ID. The user ID is matched ignoring letter case.
* **HTTP 429 Too Many Requests**: 5 failed sign-ins for one user ID, or 20 sign-ins from one IP address, within 15 minutes; blocked for 15 minutes even with the right password. See `Retry-After`.

### 1.3 Request a Password Reset
* **Endpoint**: `POST /api/v1/auth/forgot-password` (public)
* **Body**: `{"email": "alex.smith@example.com"}` (required, valid e-mail, up to 150 characters)
* **HTTP 202 Accepted**, no body, whether or not an account uses the e-mail. A known e-mail gets a link that works once, for 30 minutes; a new request replaces the previous link. More than 3 requests for one e-mail in an hour send nothing.
* **HTTP 400**: invalid e-mail. **HTTP 429**: more than 10 requests from one IP address in an hour; see `Retry-After`.

### 1.4 Reset the Password
* **Endpoint**: `POST /api/v1/auth/reset-password` (public)
* **Body**: `{"token": "<from the link>", "password": "N3w!Password"}`; the password follows the sign-up rules (8 to 72 characters, not the user ID).
* **HTTP 204 No Content**: password changed; every session started before now answers 401 `"Your password was changed. Please sign in again."`.
* **HTTP 400**: `"This link is invalid or has expired."` for a wrong, used or expired token, or a field message for a bad password.

### 1.5 Sign Out
* **Endpoint**: `POST /api/v1/auth/logout` (public)
* **HTTP 204 No Content**, with `Set-Cookie: mio_session=; Path=/api; Max-Age=0`, with or without a valid session.

---

## 2. Category Catalog Endpoints

### 2.1 Get Categories by Domain
Retrieves the user's categories from their own `category` table (built-in ones seeded at sign-up), optionally filtered by domain (`INVESTMENT`, `SAVING`, `EXPENSE`, `LIABILITY`).

* **Method**: `GET`
* **Path**: `/api/v1/categories?domain={INVESTMENT|SAVING|EXPENSE|LIABILITY}`
* **Authentication**: Session cookie (`Authenticated`)
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK**:
  ```json
  [
    {
      "code": "STOCKS",
      "domain": "INVESTMENT",
      "name": "Direct Equities / Stocks",
      "description": "Public company shares"
    },
    {
      "code": "MUTUAL_FUNDS",
      "domain": "INVESTMENT",
      "name": "Mutual Funds & ETFs",
      "description": "Index, equity, and debt funds"
    }
  ]
  ```

---

## 3. Financial Portfolio Endpoints

### 3.1 Get Lightweight Portfolio Summary
Returns top-level balance sheet metrics from the tenant's schema without loading large itemized collections.

* **Method**: `GET`
* **Path**: `/api/v1/balance/summary`
* **Authentication**: Session cookie (`Authenticated`)
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK**:
  ```json
  {
    "totalAssets": 1795650.0,
    "totalLiabilities": 547340.0,
    "netWorth": 1248310.0,
    "equityRatio": 69.52,
    "assetsByCategory": [
      { "code": "MUTUAL_FUNDS", "name": "Mutual Funds & ETFs", "amount": 1200000.0 },
      { "code": "PPF", "name": "Public Provident Fund (PPF)", "amount": 595650.0 }
    ]
  }
  ```

---

### 3.2 Get Assets Breakdown
Retrieves all asset holdings aggregated from the tenant's investments and liquid savings with pure numeric values.

* **Method**: `GET`
* **Path**: `/api/v1/balance/assets`
* **Authentication**: Session cookie (`Authenticated`)
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK**:
  ```json
  [
    {
      "id": "e7b8c2d1-4f9a-4c8e-9a1b-3c5d7e9f1a3b",
      "name": "Vanguard S&P 500 ETF",
      "categoryCode": "MUTUAL_FUNDS",
      "categoryName": "Mutual Funds & ETFs",
      "domain": "INVESTMENT",
      "value": 452300.0,
      "changeRate": 6.4,
      "updatedAt": "2026-09-20T10:30:00"
    }
  ]
  ```

---

### 3.3 List Debts
`GET /api/v1/balance/liabilities`, newest first. Needs the session cookie.

* **HTTP 200 OK**: a list of [`LiabilityItemVO`](../server/src/main/java/com/greenboard/investman/vo/balance/LiabilityItemVO.java):
  ```json
  [
    {
      "id": "b3c4d5e6-f7a8-4b2c-9d3e-4f5a6b7c8d9e",
      "name": "HDFC Home Loan",
      "domain": "LIABILITY",
      "categoryCode": "HOME_LOAN",
      "categoryName": "Home Loan / Mortgage",
      "amount": 3500000.00,
      "interestRate": 8.50,
      "remarks": "EMI on the 5th",
      "createdAt": "2026-09-20T10:00:00"
    }
  ]
  ```

`GET /api/v1/balance/liabilities/{id}` returns one debt. **HTTP 404** if it does not exist.

---

### 3.4 Create or Update Debt
`POST /api/v1/balance/liabilities` creates a debt (**HTTP 201 Created**); `PUT /api/v1/balance/liabilities/{id}` updates one (**HTTP 200 OK**, **HTTP 404** if it does not exist). Both take [`LiabilityRequestVO`](../server/src/main/java/com/greenboard/investman/vo/balance/LiabilityRequestVO.java) and return `LiabilityItemVO`:
```json
{
  "name": "HDFC Home Loan",
  "categoryCode": "HOME_LOAN",
  "amount": 3500000.00,
  "interestRate": 8.5,
  "remarks": "EMI on the 5th"
}
```
`name`, `categoryCode`, `amount` (more than 0) and `interestRate` (0 to 100) are required. **HTTP 400** with `ErrorResponseVO` if a rule fails or the category is not a LIABILITY category (`HOME_LOAN`, `AUTO_LOAN`, `PERSONAL_LOAN`, `EDUCATION_LOAN`, `CREDIT_CARD` or a custom one).

---

### 3.5 Delete Debt
`DELETE /api/v1/balance/liabilities/{id}`. **HTTP 204 No Content**; **HTTP 404** if it does not exist.

---

### 3.6 Composite Balance Endpoint (deprecated)
Deprecated: returns every asset and liability only to draw totals. Use `GET /balance/summary`, `/balance/assets` and `/balance/liabilities`. A later cleanup removes it.

* **Method**: `GET`
* **Path**: `/api/v1/balance`
* **Authentication**: Session cookie (`Authenticated`)
* **Produces**: `application/json`

---

### 3.7 Cash-Flow Summary
Totals for a month (`year` and `month`), a year (`year` only) or all time (no parameters). Transfers are counted apart and do not change net cash flow.

* **Method**: `GET`
* **Path**: `/api/v1/cash-flow/summary?year=2026&month=12`
* **Authentication**: Session cookie (`Authenticated`)
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK** (`expenseByCategory` is largest first):
  ```json
  {
    "totalIncome": 80000.00,
    "totalExpense": 10000.00,
    "netCashFlow": 70000.00,
    "savingsRate": 87.5,
    "totalTransfer": 0,
    "expenseByCategory": [
      { "code": "FOOD_DINING", "name": "Food & Dining", "amount": 6000.00 },
      { "code": "TRANSPORTATION", "name": "Transportation & Fuel", "amount": 4000.00 }
    ]
  }
  ```

---

## 4. Investment Endpoints

All `/api/v1/investments` endpoints need the session cookie and return [`HoldingVO`](../server/src/main/java/com/greenboard/investman/vo/investment/HoldingVO.java) (a list for 4.1). Amounts are plain JSON numbers in rupees.

### 4.1 List Holdings
`GET /api/v1/investments`, newest first.

* **HTTP 200 OK**:
  ```json
  [
    {
      "id": "c4d5e6f7-a8b9-4c3d-0e4f-5a6b7c8d9e0f",
      "name": "Nifty 50 Index Fund",
      "categoryCode": "MUTUAL_FUNDS",
      "categoryName": "Mutual Funds",
      "quantity": 12.345,
      "unitPrice": 8100.0,
      "buyingPrice": 100000.00,
      "percentChange": 20.00,
      "investmentDate": "2026-09-20T00:00:00",
      "sold": false,
      "sellingPrice": null,
      "soldDate": null,
      "currentValue": 120000.00,
      "gain": 20000.00,
      "gainPercentage": 20.00,
      "remarks": null
    }
  ]
  ```
  `currentValue` is `buyingPrice × (1 + percentChange ÷ 100)` while held and `null` once sold. `gain` and `gainPercentage` are unrealized while held and realized (`sellingPrice − buyingPrice`) once sold.

### 4.2 Get Holding
`GET /api/v1/investments/{id}`. **HTTP 400** if it does not exist.

### 4.3 Create Holding
`POST /api/v1/investments` with [`InvestmentRequestVO`](../server/src/main/java/com/greenboard/investman/vo/investment/InvestmentRequestVO.java):
```json
{
  "assetName": "Nifty 50 Index Fund",
  "categoryCode": "MUTUAL_FUNDS",
  "buyingPrice": 100000.00,
  "quantity": 12.345,
  "unitPrice": 8100.4050,
  "investmentDate": "2026-09-20T00:00:00",
  "percentChange": 0,
  "remarks": "SIP"
}
```
`quantity` defaults to 1 and may be fractional; `unitPrice` defaults to `buyingPrice ÷ quantity`. **HTTP 201 Created**.

### 4.4 Update Holding
`PUT /api/v1/investments/{id}` with the same body. It never changes sold state or sale details. **HTTP 200 OK**.

### 4.5 Delete Holding
`DELETE /api/v1/investments/{id}`. **HTTP 204 No Content**.

### 4.6 Sell Holding
`PATCH /api/v1/investments/{id}/sold` with `{"sellingPrice": 60000.00, "soldDate": "2026-12-01T00:00:00"}` (`soldDate` defaults to now). On a gain it also adds one Capital Gains income entry for the gain; a loss adds none. The sale and the entry are saved together or not at all. **HTTP 200 OK**; **HTTP 409 Conflict** if it is already sold.

### 4.7 Update % Change
`PATCH /api/v1/investments/{id}/percentage` with `{"percentChange": 12.5}`. **HTTP 200 OK**.

### 4.8 Investment Summary
`GET /api/v1/investments/summary` returns [`InvestmentSummaryVO`](../server/src/main/java/com/greenboard/investman/vo/investment/InvestmentSummaryVO.java):
```json
{
  "totalInvested": 100000.00,
  "currentPortfolioValue": 110000.00,
  "unrealizedProfitLoss": 10000.00,
  "unrealizedProfitLossPercentage": 10.00,
  "realizedProfitLoss": 10000.00,
  "realizedProfitLossPercentage": 20.00,
  "totalReturn": 20000.00,
  "totalReturnPercentage": 13.33,
  "totalHoldingsCount": 2,
  "activeHoldingsCount": 1,
  "soldHoldingsCount": 1
}
```
`totalInvested` and `currentPortfolioValue` cover held holdings only; realized figures cover sold ones; `totalReturn` is unrealized plus realized over the cost of all holdings. Every figure is 0 with no holdings.

---

## 5. Savings Endpoints

All `/api/v1/savings` endpoints need the session cookie and return [`SavingVO`](../server/src/main/java/com/greenboard/investman/vo/saving/SavingVO.java) (a list for 5.1). Dates are `yyyy-MM-dd`; amounts are plain JSON numbers in rupees. Savings count toward total assets in 3.1 and 3.2.

### 5.1 List Savings
`GET /api/v1/savings`, newest `savingDate` first.

* **HTTP 200 OK**:
  ```json
  [
    {
      "id": "0b1c2d3e-4f5a-4b6c-8d7e-9f0a1b2c3d4e",
      "name": "SBI PPF",
      "categoryCode": "PPF",
      "categoryName": "Public Provident Fund (PPF)",
      "amount": 200000.00,
      "interestRate": 7.10,
      "savingDate": "2026-04-01",
      "maturityDate": "2041-03-31",
      "remarks": null
    }
  ]
  ```

### 5.2 Get Saving
`GET /api/v1/savings/{id}`. **HTTP 404** if it does not exist.

### 5.3 Create Saving
`POST /api/v1/savings` with [`SavingRequestVO`](../server/src/main/java/com/greenboard/investman/vo/saving/SavingRequestVO.java):
```json
{
  "name": "SBI PPF",
  "categoryCode": "PPF",
  "amount": 200000.00,
  "interestRate": 7.10,
  "savingDate": "2026-04-01",
  "maturityDate": "2041-03-31",
  "remarks": null
}
```
`name` (up to 150 characters), `categoryCode`, `amount` (0 to 9,999,999,999,999.99) and `savingDate` (not in the future, India time) are required; `interestRate` is 0 to 100; `remarks` is up to 255 characters. **HTTP 201 Created**; **HTTP 400** with `ErrorResponseVO` if a rule fails or the category is not a SAVING category.

### 5.4 Update Saving
`PUT /api/v1/savings/{id}` with the same body and rules. **HTTP 200 OK**; **HTTP 404** if it does not exist.

### 5.5 Delete Saving
`DELETE /api/v1/savings/{id}`. **HTTP 204 No Content**; **HTTP 404** if it does not exist.

---

## 6. User Profile Endpoints

### 6.1 Get Current User Profile
Retrieves the profile information for the active tenant from `tenant_<uuid>.user_profile`.

* **Method**: `GET`
* **Path**: `/api/v1/users/profile`
* **Authentication**: Session cookie; open to all, so the app can ask on start who is signed in
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK**:
  ```json
  {
    "firstName": "Alex",
    "middleName": "J",
    "lastName": "Smith",
    "email": "alex.smith@example.com",
    "mobile": "+91 98765 43210"
  }
  ```
* **HTTP 204 No Content**: nobody is signed in.

### 6.2 Correct Profile Details
* **Method / Path**: `PUT /api/v1/users/profile`, session cookie
* **Body** ([`UserProfileUpdateVO`](../server/src/main/java/com/greenboard/investman/vo/user/UserProfileUpdateVO.java)): `firstName`, `middleName`, `lastName`, `email`, `mobile`, with the sign-up rules. The e-mail also becomes the password-reset address.
* **Responses**: **200** the saved profile; **400** a rule fails; **409** `"That e-mail is already used by another account."`

### 6.3 Download All My Data
* **Method / Path**: `GET /api/v1/users/me/export`, session cookie
* **Response 200**: `Content-Disposition: attachment; filename="mio-wealth-<userId>-<yyyy-MM-dd>.json"`, body `{exportedAt, userId, profile, investments, savings, debts, transactions, categories}`, each list in the same format as its own endpoint.

### 6.4 Delete My Account
* **Method / Path**: `POST /api/v1/users/me/delete`, session cookie
* **Body**: `{"password": "..."}`
* **Responses**: **204** the sign-in record and the user's schema are gone and the session cookie is cleared; **403** `"That password is wrong."`, nothing deleted; **429** too many wrong passwords (they count with failed sign-ins, 5 per 15 minutes).

---

## 7. Errors and Field Limits

Every error answer is an `ErrorResponseVO` (`timestamp`, `status`, `error`, `message`, `path`). The status codes and messages are listed in [low-level-design.md section 5](low-level-design.md#5-global-exception-handling--error-envelope). Text fields are trimmed before they are checked (passwords are kept as typed), and list endpoints return at most 100 rows per page whatever `size` asks for.

| Request | Field | Rule |
|---|---|---|
| All amounts (`buyingPrice`, `sellingPrice`, cash `amount`, debt `amount`, saving `amount`) | money | at most 13 digits before and 2 after the decimal point; more than 0, except `sellingPrice` and saving `amount`, which may be 0 |
| Investment | `assetName` | required, up to 150 characters |
| Investment | `quantity` | more than 0, up to 12 digits before and 8 after the point; 1 when left out |
| Investment | `unitPrice` | more than 0, up to 15 digits before and 4 after the point; worked out from the total when left out |
| Investment | `percentChange` | -100 to 100000, 2 decimals |
| Investment | `investmentDate` | not in the future (India time) |
| Investment sale | `soldDate` | not in the future and not before the investment date |
| Cash entry | `title` | required, up to 150 characters |
| Cash entry | `transactionDate` | required, not in the future |
| Cash entry | `categoryCode` | must belong to the entry's type (an INCOME category for income, and so on) |
| Cash entry | `remarks` | up to 500 characters |
| Cash entry transfer | `source` / `destination` | up to 100 characters; `transferKind` required |
| Cash entry tax | `financialYear` | up to 10 characters; worked out from the date when left out |
| Debt | `name` | required, up to 150 characters; `interestRate` 0 to 100 |
| Saving | `name` | required, up to 150 characters; `interestRate` 0 to 100 |
| Category | `code` | 2 to 50 capital letters, digits or underscores; an existing code answers **409** |
| Category | `name` / `description` | up to 100 / 255 characters |
| Debt, saving, investment | `remarks` | up to 255 characters |
