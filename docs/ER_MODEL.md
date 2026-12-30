
# Entity Relationship Model

## OOP Banking Management System

### Entities

#### 1. Customer
- id (Primary Key)
- name
- email
- password_hash
- role
- created_at

#### 2. Account
- account_number (Primary Key)
- customer_id (Foreign Key)
- account_type
- balance
- overdraft_limit
- created_at

#### 3. Transaction
- id (Primary Key)
- account_number (Foreign Key)
- tx_type
- amount
- created_at

### Relationships

1. One customer can have multiple bank accounts.
2. Each bank account belongs to one customer.
3. One bank account can have multiple transactions.
4. Each transaction belongs to one bank account.

### ER Diagram

```mermaid
erDiagram
    CUSTOMER ||--o{ ACCOUNT : owns
    ACCOUNT ||--o{ TRANSACTION : records

    CUSTOMER {
        varchar id PK
        varchar name
        varchar email
        varchar password_hash
        enum role
        datetime created_at
    }

    ACCOUNT {
        varchar account_number PK
        varchar customer_id FK
        enum account_type
        decimal balance
        decimal overdraft_limit
        datetime created_at
    }

    TRANSACTION {
        int id PK
        varchar account_number FK
        varchar tx_type
        decimal amount
        datetime created_at
    }
```

### Database

The database is named `bank` and contains three main tables:

- customer
- account
- transaction

MySQL 8.0 is used for database management.
