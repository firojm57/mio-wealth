# Database Schema & Persistence Specification

This document provides the authoritative, field-by-field specification of the relational database schema, entity relationships, Schema-per-Tenant isolation, constraints, indexes, UUID primary keys, and Flyway migration architecture for **Mio Wealth**.

---

## 1. Schema-per-Tenant Database Topology

Mio Wealth uses an enterprise **Schema-per-Tenant** architecture in PostgreSQL. Global authentication and the master catalog are stored in the shared `public` schema, while each user's financial domain data is completely isolated within a dedicated tenant schema.

```mermaid
erDiagram
    %% Master Public Schema
    public_user_login {
        varchar(36) id PK "UUID v4 Primary Key"
        varchar(100) user_id UK "Sign-in ID, unique ignoring case"
        varchar(255) password "BCrypt Encrypted Hash"
        varchar(64) tenant_schema UK "Dedicated Schema Name (tenant_<uuid>)"
        varchar(150) email UK "Unique ignoring case"
        timestamptz password_changed_at "Tokens issued before this are refused"
        char(64) reset_token_hash UK "SHA-256 of the open reset link's secret"
        timestamptz reset_token_expires_at "Reset link expiry"
        timestamp created_at "Account Creation Timestamp"
    }

    public_financial_category {
        varchar(50) code PK "Natural Primary Key (e.g. STOCKS, PF, HOME_LOAN)"
        varchar(20) domain "Domain Enum (INVESTMENT, SAVING, EXPENSE, LIABILITY)"
        varchar(100) name "Human-readable Display Name"
        varchar(255) description "Catalog Description"
    }

    %% Tenant Schema Entities
    tenant_user_profile ||--o{ tenant_user_address : "has addresses (1:N)"
    public_financial_category ||--o{ tenant_investment : "classifies"
    public_financial_category ||--o{ tenant_saving : "classifies"
    public_financial_category ||--o{ tenant_liability : "classifies"
    public_financial_category ||--o{ tenant_expense : "classifies"

    tenant_user_profile {
        varchar(36) user_profile_id PK "UUID v4 Surrogate ID"
        varchar(100) first_name "Required First Name"
        varchar(100) middle_name "Optional Middle Name"
        varchar(100) last_name "Required Last Name"
        varchar(150) email_id "Email Address"
        varchar(30) mobile_number "Phone Number"
        varchar(255) profile_picture "Avatar URL / Path"
        timestamp created_on "Audit Creation Timestamp"
        timestamp updated_on "Audit Last Modified Timestamp"
        timestamp last_login "Audit Last Login Timestamp"
    }

    tenant_user_address {
        varchar(36) address_id PK "UUID v4 Primary Key"
        varchar(36) user_profile_id FK "Foreign Key to user_profile"
        varchar(255) line1 "Street Address Line 1"
        varchar(255) line2 "Apartment / Suite"
        varchar(100) city "City"
        varchar(100) state "State / Province"
        varchar(100) country "Country"
        varchar(20) postal_code "ZIP / Postal Code"
    }

    tenant_investment {
        varchar(36) id PK "UUID v4 Primary Key"
        varchar(150) asset_name "Holding Name"
        varchar(50) category_code FK "Category"
        numeric(15_2) buying_price "Total Cost"
        numeric(20_8) quantity "Units (fractional allowed)"
        numeric(19_4) unit_price "Cost per Unit"
        timestamp investment_date "Bought At"
        boolean is_sold "Sold Flag"
        numeric(15_2) selling_price "Sale Proceeds"
        timestamp sold_date "Sold At"
        numeric(7_2) percent_change "Value Change %"
        varchar(255) remarks "Notes"
        varchar(255) tags "Tags"
    }

    tenant_saving {
        varchar(36) id PK "UUID v4 Primary Key"
        varchar(150) name "Account Name"
        numeric(15_2) amount "Balance"
        numeric(7_2) interest_rate "Interest Rate %"
        date saving_date "Since"
        date maturity_date "Matures On"
        varchar(255) remarks "Notes"
        varchar(255) tags "Tags"
        varchar(50) category_code FK "Category"
    }

    tenant_liability {
        varchar(36) id PK "UUID v4 Primary Key"
        varchar(150) name "Debt / Loan Label"
        numeric(15_2) amount "Outstanding Balance"
        numeric(7_2) interest_rate "Annual Interest Rate %"
        timestamp created_at "Creation Timestamp"
        varchar(255) remarks "Notes"
        varchar(255) tags "Tags"
        varchar(50) category_code FK "Category"
    }

    tenant_expense {
        varchar(36) id PK "UUID v4 Primary Key"
        varchar(150) title "Expense Description"
        varchar(50) category_code FK "Foreign Key to public.financial_category"
        double_precision amount "Expenditure Amount"
        timestamp expense_date "Transaction Date"
        varchar(50) payment_method "Payment Channel (UPI, CARD, CASH)"
        varchar(255) tags "Expense Tags"
    }
```

---

## 2. Shared Master Schema (`public`)

### 2.1 `public.financial_category`
Represents the global canonical catalog for all four financial domains (`INVESTMENT`, `SAVING`, `EXPENSE`, `LIABILITY`). Uses a natural primary key.
* **JPA Entity**: [`com.greenboard.investman.model.category.FinancialCategory`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/category/FinancialCategory.java)
* **Table Declaration**: `@Table(name = "financial_category", schema = "public")`

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `code` | `VARCHAR(50)` | `NOT NULL` | `PRIMARY KEY` | Natural unique code (e.g., `STOCKS`, `PF`, `HOME_LOAN`). |
| `domain` | `VARCHAR(20)` | `NOT NULL` | — | Domain enum: `INVESTMENT`, `SAVING`, `EXPENSE`, `LIABILITY`. |
| `name` | `VARCHAR(100)` | `NOT NULL` | — | Human-readable display label. |
| `description` | `VARCHAR(255)` | `NULL` | — | Detailed classification summary. |

**Pre-Seeded Master Catalog Data**:
- **INVESTMENT**: `STOCKS`, `MUTUAL_FUNDS`, `REAL_ESTATE`, `FIXED_DEPOSIT`, `CRYPTO`, `GOLD`, `BONDS`
- **SAVING**: `PF`, `PPF`, `SSY`, `SAVINGS_ACCOUNT`, `RECURRING_DEPOSIT`, `NPS`
- **EXPENSE**: `GROCERY`, `UTILITIES`, `HOUSING`, `TRANSPORT`, `HEALTHCARE`, `ENTERTAINMENT`, `EDUCATION`, `MISCELLANEOUS`
- **LIABILITY**: `HOME_LOAN`, `AUTO_LOAN`, `PERSONAL_LOAN`, `EDUCATION_LOAN`, `CREDIT_CARD_DEBT`

---

### 2.2 `public.user_login`
Represents authentication credentials and tenant routing assignments.
* **JPA Entity**: [`com.greenboard.investman.model.user.User`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/user/User.java)
* **Table Declaration**: `@Table(name = "user_login", schema = "public")`

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `user_id` | `VARCHAR(100)` | `NOT NULL` | `UNIQUE`, unique on `lower(user_id)` | Sign-in ID, stored as typed. |
| `password` | `VARCHAR(255)` | `NOT NULL` | — | BCrypt-hashed password string. |
| `tenant_schema` | `VARCHAR(64)` | `NOT NULL` | `UNIQUE` | Assigned schema name (e.g., `tenant_<uuid>`). |
| `email` | `VARCHAR(150)` | `NOT NULL` | unique on `lower(email)` | Address for password reset links. |
| `password_changed_at` | `TIMESTAMPTZ` | — | — | Last password reset; tokens issued before it are refused. |
| `reset_token_hash` | `CHAR(64)` | — | `UNIQUE` | SHA-256 hex of the one open reset link's secret; never the secret. |
| `reset_token_expires_at` | `TIMESTAMPTZ` | — | — | When that link stops working (30 minutes). |
| `created_at` | `TIMESTAMP` | `NOT NULL` | `DEFAULT CURRENT_TIMESTAMP` | Account registration timestamp. |

---

## 3. Tenant-Specific Schema Specification (`tenant_<uuid>`)

Each tenant schema houses isolated user records completely devoid of `user_id` foreign keys.

### 3.1 `user_profile`
Stores personal details for the tenant account holder.
* **JPA Entity**: [`com.greenboard.investman.model.user.UserProfile`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/user/UserProfile.java)

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `user_profile_id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `first_name` | `VARCHAR(100)` | `NOT NULL` | — | First name of the account holder. |
| `middle_name` | `VARCHAR(100)` | `NULL` | — | Optional middle name. |
| `last_name` | `VARCHAR(100)` | `NOT NULL` | — | Last name / surname. |
| `email_id` | `VARCHAR(150)` | `NOT NULL` | — | Primary contact email address. |
| `mobile_number` | `VARCHAR(30)` | `NULL` | — | Telephone number. |
| `profile_picture`| `VARCHAR(255)` | `NULL` | — | Profile avatar URL or storage path. |
| `created_on` | `TIMESTAMP` | `NOT NULL` | `DEFAULT CURRENT_TIMESTAMP` | Creation timestamp. |
| `updated_on` | `TIMESTAMP` | `NOT NULL` | `DEFAULT CURRENT_TIMESTAMP` | Last profile update timestamp. |
| `last_login` | `TIMESTAMP` | `NOT NULL` | `DEFAULT CURRENT_TIMESTAMP` | Most recent login timestamp. |

---

### 3.2 `user_address`
Stores physical residential or billing addresses for the tenant.
* **JPA Entity**: [`com.greenboard.investman.model.user.Address`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/user/Address.java)

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `address_id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `user_profile_id`| `VARCHAR(36)` | `NOT NULL` | `FK (user_profile)` | Foreign key to `user_profile`. |
| `line1` | `VARCHAR(255)` | `NULL` | — | Primary street address line. |
| `line2` | `VARCHAR(255)` | `NULL` | — | Suite, apartment, or flat number. |
| `city` | `VARCHAR(100)` | `NULL` | — | Municipality / city. |
| `state` | `VARCHAR(100)` | `NULL` | — | State or province. |
| `country` | `VARCHAR(100)` | `NULL` | — | Country name or ISO code. |
| `postal_code` | `VARCHAR(20)` | `NULL` | — | Postal / ZIP code. |

* **Foreign Key**: `CONSTRAINT fk_user_address_profile FOREIGN KEY (user_profile_id) REFERENCES user_profile(user_profile_id) ON DELETE CASCADE`

---

### 3.3 `investment`
Stores portfolio holdings, equities, funds, real estate, and bonds owned by the tenant.
* **JPA Entity**: [`com.greenboard.investman.model.investment.Investment`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/investment/Investment.java)

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `asset_name` | `VARCHAR(150)` | `NOT NULL` | — | Holding name. |
| `category_code` | `VARCHAR(50)` | `NOT NULL` | `FK (category)` | Investment category. |
| `buying_price` | `NUMERIC(15,2)` | `NOT NULL` | `DEFAULT 0` | Total cost in rupees. |
| `quantity` | `NUMERIC(20,8)` | `NOT NULL` | `DEFAULT 1` | Units held; fractional mutual fund units allowed. |
| `unit_price` | `NUMERIC(19,4)` | `NOT NULL` | `DEFAULT 0` | Cost per unit. |
| `investment_date`| `TIMESTAMP` | `NOT NULL` | `DEFAULT CURRENT_TIMESTAMP` | When it was bought. |
| `is_sold` | `BOOLEAN` | `NOT NULL` | `DEFAULT false` | Whether it was sold. |
| `selling_price` | `NUMERIC(15,2)` | `NULL` | — | Sale proceeds. |
| `sold_date` | `TIMESTAMP` | `NULL` | — | When it was sold. |
| `percent_change` | `NUMERIC(7,2)` | `NULL` | `DEFAULT 0` | Change in value since purchase, in percent. |
| `remarks` | `VARCHAR(255)` | `NULL` | — | Notes. |
| `tags` | `VARCHAR(255)` | `NULL` | — | Tags. |

* **Foreign Key**: `CONSTRAINT fk_investment_category FOREIGN KEY (category_code) REFERENCES category(code)`

---

### 3.4 `saving`
Tracks liquid cash, bank deposits, provident funds, and emergency balances.
* **JPA Entity**: [`com.greenboard.investman.model.saving.Saving`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/saving/Saving.java)

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `name`| `VARCHAR(150)`| `NOT NULL` | — | Account name, e.g. "SBI PPF". |
| `amount` | `NUMERIC(15,2)` | `NOT NULL` | `DEFAULT 0` | Balance in rupees. |
| `interest_rate` | `NUMERIC(7,2)` | `NULL` | — | Annual interest rate in percent. |
| `saving_date` | `DATE` | `NOT NULL` | `DEFAULT CURRENT_DATE` | Day the account was opened or first recorded. |
| `maturity_date` | `DATE` | `NULL` | — | Day it matures, if it does. |
| `remarks` | `VARCHAR(255)` | `NULL` | — | Notes. |
| `tags` | `VARCHAR(255)` | `NULL` | — | Comma-separated tags. |
| `category_code` | `VARCHAR(50)` | `NOT NULL` | `FK (category)` | Saving category (e.g. `PPF`). |

* **Foreign Key**: `CONSTRAINT fk_saving_category FOREIGN KEY (category_code) REFERENCES category(code)`

---

### 3.5 `liability`
Tracks debt obligations, mortgages, vehicle loans, and credit card balances.
* **JPA Entity**: [`com.greenboard.investman.model.liability.Liability`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/liability/Liability.java)

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `name` | `VARCHAR(150)` | `NOT NULL` | — | Loan label. |
| `amount` | `NUMERIC(15,2)` | `NOT NULL` | `DEFAULT 0` | Outstanding balance in rupees. |
| `interest_rate`| `NUMERIC(7,2)` | `NOT NULL` | `DEFAULT 0` | Annual interest rate in percent. |
| `created_at` | `TIMESTAMP` | `NOT NULL` | `DEFAULT CURRENT_TIMESTAMP` | Creation timestamp. |
| `remarks` | `VARCHAR(255)` | `NULL` | — | Notes. |
| `tags` | `VARCHAR(255)` | `NULL` | — | Tags. |
| `category_code` | `VARCHAR(50)` | `NOT NULL` | `FK (category)` | Liability category (e.g. `HOME_LOAN`). |

* **Foreign Key**: `CONSTRAINT fk_liability_category FOREIGN KEY (category_code) REFERENCES category(code)`

---

### 3.6 `expense`
Tracks recurring and ad-hoc expenditures.
* **JPA Entity**: [`com.greenboard.investman.model.expense.Expense`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/model/expense/Expense.java)

| Column | SQL Type | Modifiers | Constraints | Description |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `VARCHAR(36)` | `NOT NULL` | `PRIMARY KEY` | Auto-generated UUID v4 key. |
| `title` | `VARCHAR(150)` | `NOT NULL` | — | Expense label. |
| `category_code` | `VARCHAR(50)` | `NOT NULL` | `FK (public.financial_category)` | Link to category (e.g. `GROCERY`). |
| `amount` | `DOUBLE PRECISION`| `NOT NULL` | — | Outflow expenditure. |
| `expense_date` | `TIMESTAMP` | `NOT NULL` | — | Date of transaction. |
| `payment_method`| `VARCHAR(50)` | `NULL` | — | Payment channel (`UPI`, `CARD`, `CASH`). |
| `tags` | `VARCHAR(255)` | `NULL` | — | Budget tags. |

* **Foreign Key**: `CONSTRAINT fk_expense_category FOREIGN KEY (category_code) REFERENCES public.financial_category(code)`

---

## 4. Multi-Tier Flyway Migration Architecture

Database evolution is structured into shared and tenant-scoped migration paths:

1. **Shared Master Migration**:
   - Path: `server/src/main/resources/db/migration/shared/`
   - File: `V1__init_shared_schema.sql`
   - Executed automatically on application boot to establish `public.financial_category` and `public.user_login`.
2. **Tenant Schema Migration**:
   - Path: `server/src/main/resources/db/migration/tenants/`
   - File: `V1__init_tenant_tables.sql`
   - Executed programmatically by [`TenantProvisioningService`](file:///d:/F_Drive/github/mio-wealth/server/src/main/java/com/greenboard/investman/multitenancy/TenantProvisioningService.java) when a user signs up, and for every existing tenant schema at start-up, before the web server opens. A failure in any schema stops start-up (see `high-level-architecture.md`, start-up order).
3. **Safety & Integrity**:
   - Hibernate's `hbm2ddl.auto` is forced to `none` in `SchemaMultiTenantConnectionProvider`, so no setting or environment variable lets Hibernate change a schema at runtime. Flyway alone owns the schema.
   - Flyway validates applied migrations on every migrate, for the shared schema and each tenant schema. A changed applied migration stops that schema; nothing repairs it automatically.
   - All migrations execute within transactional boundaries. **Tenant migrations must be transactional**: no `CREATE INDEX CONCURRENTLY` or other statement PostgreSQL cannot run in a transaction, so a failed script leaves the schema at its previous version.
4. **Schema change rule**:
   - Until the first release, every schema change edits the `CREATE` statements in the existing `V1` scripts. No `V2`, no `ALTER`.
   - Because `V1`'s checksum then changes, recreate your local database after pulling such a change (`docker compose down -v`, or drop and recreate `investmanDB`).
   - From the first release on, `V1` is frozen and every schema change is a new versioned migration.
