# REST API Specification & Contract Reference

This document provides the authoritative API specification for all REST endpoints exposed by the **Mio Wealth** backend server. All payloads adhere to Clean Code principles: zero UI formatting (no currency symbols or artificial display strings) and strictly typed raw numeric and UUID values with automatic tenant schema routing.

---

## 1. Authentication Endpoints

### 1.1 User Self-Registration
Creates a master login account, assigns a cryptographically unique tenant schema, provisions the isolated schema using Flyway, and seeds the tenant profile.

* **Method**: `POST`
* **Path**: `/api/v1/auth/register`
* **Authentication**: None (`Public`)
* **Consumes**: `application/json`
* **Produces**: `application/json`

#### Request Body ([`UserRegisterVO`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/vo/auth/UserRegisterVO.java)):
```json
{
  "username": "alex_smith",
  "password": "SecurePassword123!",
  "firstName": "Alex",
  "middleName": "J",
  "lastName": "Smith",
  "email": "alex.smith@example.com",
  "mobile": "+1-555-0199"
}
```

| Field | Type | Required | Validation Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `username` | `String` | Yes | `@NotBlank` | Unique account login username. |
| `password` | `String` | Yes | `@NotBlank`, min 6 chars | Raw password to be BCrypt encrypted. |
| `firstName` | `String` | Yes | `@NotBlank` | Investor's given name. |
| `middleName`| `String` | No | Optional | Investor's middle name. |
| `lastName` | `String` | Yes | `@NotBlank` | Investor's surname. |
| `email` | `String` | Yes | `@NotBlank`, `@Email` | Valid email address. |
| `mobile` | `String` | No | Optional | Telephone number. |

#### Responses:
* **HTTP 201 Created**:
  ```json
  {
    "status": "Success",
    "message": null
  }
  ```
* **HTTP 400 Bad Request**:
  ```json
  {
    "timestamp": "2026-09-20T10:00:00",
    "status": 400,
    "error": "Bad Request",
    "message": "Username already exists.",
    "path": "/api/v1/auth/register"
  }
  ```

---

### 1.2 User Sign In / Token Generation
Validates user credentials against `public.user_login` and returns a signed 24-hour JWT Bearer token containing the user identity and assigned `tenant` schema claim.

* **Method**: `POST`
* **Path**: `/api/v1/auth/login`
* **Authentication**: None (`Public`)
* **Consumes**: `application/json`
* **Produces**: `application/json`

#### Request Body ([`AuthRequestVO`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/vo/auth/AuthRequestVO.java)):
```json
{
  "username": "alex_smith",
  "password": "SecurePassword123!"
}
```

#### Responses:
* **HTTP 200 OK**:
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhbGV4X3NtaXRoIiwidGVuYW50IjoidGVuYW50X2ExYjJjM2Q0Li4uIn0...",
    "tokenType": "Bearer",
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
* **HTTP 401 Unauthorized**: Invalid credentials.

---

## 2. Category Catalog Endpoints

### 2.1 Get Categories by Domain
Retrieves canonical master categories from `public.financial_category`, optionally filtered by domain (`INVESTMENT`, `SAVING`, `EXPENSE`, `LIABILITY`).

* **Method**: `GET`
* **Path**: `/api/v1/categories?domain={INVESTMENT|SAVING|EXPENSE|LIABILITY}`
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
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
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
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
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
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
      "tags": "#retirement #equity",
      "updatedAt": "2026-09-20T10:30:00"
    }
  ]
  ```

---

### 3.3 Get Liabilities Breakdown
Retrieves user debt obligations from the tenant's schema.

* **Method**: `GET`
* **Path**: `/api/v1/balance/liabilities`
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK**:
  ```json
  [
    {
      "id": "b3c4d5e6-f7a8-4b2c-9d3e-4f5a6b7c8d9e",
      "name": "Home Mortgage Loan",
      "categoryCode": "HOME_LOAN",
      "categoryName": "Home Mortgage Loan",
      "domain": "LIABILITY",
      "amount": 512140.0,
      "interestRate": 8.5,
      "tags": "#tax_deductible",
      "createdAt": "2026-09-20T10:00:00"
    }
  ]
  ```

---

### 3.4 Create Liability
Adds a new liability or loan obligation to the tenant schema.

* **Method**: `POST`
* **Path**: `/api/v1/balance/liabilities`
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
* **Consumes**: `application/json`
* **Produces**: `application/json`

#### Request Body ([`LiabilityRequestVO`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/vo/balance/LiabilityRequestVO.java)):
```json
{
  "name": "Car Loan",
  "categoryCode": "AUTO_LOAN",
  "amount": 450000.0,
  "interestRate": 9.2,
  "tags": "#vehicle"
}
```

#### Responses:
* **HTTP 201 Created**: Returns created [`LiabilityItemVO`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/vo/balance/LiabilityItemVO.java).

---

### 3.5 Delete Liability
Deletes a liability obligation by its UUID from the tenant schema.

* **Method**: `DELETE`
* **Path**: `/api/v1/balance/liabilities/{id}`
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)

#### Responses:
* **HTTP 204 No Content**: Deleted successfully.

---

### 3.6 Composite Balance Endpoint (deprecated)
Deprecated: returns every asset and liability only to draw totals. Use `GET /balance/summary`, `/balance/assets` and `/balance/liabilities`. A later cleanup removes it.

* **Method**: `GET`
* **Path**: `/api/v1/balance`
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
* **Produces**: `application/json`

---

### 3.7 Cash-Flow Summary
Totals for a month (`year` and `month`), a year (`year` only) or all time (no parameters). Transfers are counted apart and do not change net cash flow.

* **Method**: `GET`
* **Path**: `/api/v1/cash-flow/summary?year=2026&month=12`
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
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

All `/api/v1/investments` endpoints need `Bearer <JWT_TOKEN>` and return [`HoldingVO`](../server/src/main/java/com/greenboard/investman/vo/investment/HoldingVO.java) (a list for 4.1). Amounts are plain JSON numbers in rupees.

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
      "remarks": null,
      "tags": "LONG_TERM"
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
  "remarks": "SIP",
  "tags": "LONG_TERM"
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

All `/api/v1/savings` endpoints need `Bearer <JWT_TOKEN>` and return [`SavingVO`](../server/src/main/java/com/greenboard/investman/vo/saving/SavingVO.java) (a list for 5.1). Dates are `yyyy-MM-dd`; amounts are plain JSON numbers in rupees. Savings count toward total assets in 3.1 and 3.2.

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
      "remarks": null,
      "tags": "Tax-saving"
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
  "remarks": null,
  "tags": "Tax-saving"
}
```
`name` (up to 150 characters), `categoryCode`, `amount` (0 to 9,999,999,999,999.99) and `savingDate` (not in the future, India time) are required; `interestRate` is 0 to 100; `remarks` and `tags` are up to 255 characters. **HTTP 201 Created**; **HTTP 400** with `ErrorResponseVO` if a rule fails or the category is not a SAVING category.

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
* **Authentication**: `Bearer <JWT_TOKEN>` (`Authenticated`)
* **Produces**: `application/json`

#### Responses:
* **HTTP 200 OK**:
  ```json
  {
    "firstName": "Alex",
    "middleName": "J",
    "lastName": "Smith",
    "email": "alex.smith@example.com",
    "mobile": "+1-555-0199",
    "addressVOS": []
  }
  ```
