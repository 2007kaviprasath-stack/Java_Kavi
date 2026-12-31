-- ============================================================
-- Supabase (PostgreSQL) schema for OOP Bank
-- Paste and run this once in Supabase Dashboard -> SQL Editor.
-- ============================================================

CREATE TABLE IF NOT EXISTS customer (
    id VARCHAR(32) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255),
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER'
        CHECK (role IN ('ADMIN', 'TELLER', 'CUSTOMER')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS account (
    account_number VARCHAR(16) PRIMARY KEY,
    customer_id VARCHAR(32) NOT NULL,
    account_type VARCHAR(20) NOT NULL
        CHECK (account_type IN ('SAVINGS', 'CURRENT')),
    balance DECIMAL(15, 2) NOT NULL,
    overdraft_limit DECIMAL(15, 2),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_account_customer
        FOREIGN KEY (customer_id)
        REFERENCES customer(id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_account_type_balance
    ON account (account_type, balance);

CREATE TABLE IF NOT EXISTS "transaction" (
    id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(16) NOT NULL,
    tx_type VARCHAR(20) NOT NULL
        CHECK (tx_type IN ('DEPOSIT', 'WITHDRAW', 'TRANSFER_IN', 'TRANSFER_OUT', 'INTEREST')),
    amount DECIMAL(15, 2) NOT NULL,
    balance_after DECIMAL(15, 2) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tx_account
        FOREIGN KEY (account_number)
        REFERENCES account(account_number)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_tx_account_created
    ON "transaction" (account_number, created_at);

CREATE INDEX IF NOT EXISTS idx_tx_type
    ON "transaction" (tx_type);

CREATE TABLE IF NOT EXISTS idempotency_key (
    key_value VARCHAR(64) PRIMARY KEY,
    endpoint VARCHAR(128) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_idem_expires
    ON idempotency_key (expires_at);
