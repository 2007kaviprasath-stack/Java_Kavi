-- ============================================================
-- Phase 10 delta (MySQL 8.0 compatible)
-- Run in MySQL Command Prompt once, after schema.sql + schema_v4.sql.
-- ============================================================
USE bank;

-- 1. Idempotency table — persists client-provided Idempotency-Key
--    for POST /api/transactions/transfer so retries return the same result.
CREATE TABLE IF NOT EXISTS idempotency_key (
    key_value     VARCHAR(64)  PRIMARY KEY,
    endpoint      VARCHAR(128) NOT NULL,
    request_hash  VARCHAR(64)  NOT NULL,
    response_json TEXT         NOT NULL,
    created_at    DATETIME     NOT NULL,
    expires_at    DATETIME     NOT NULL,
    INDEX idx_idem_expires (expires_at)
) ENGINE=InnoDB;

-- 2. Optimistic locking on account (new @Version column)
--    (If this says "Duplicate column name 'version'", you already ran it.)
ALTER TABLE account
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

-- ============================================================
-- Verification queries
-- ============================================================
-- SHOW COLUMNS FROM account;          -- expect `version` row
-- SHOW TABLES LIKE 'idempotency_key'; -- expect 1 row

-- 3. Align column types with JPA entities (for fresh Docker MySQL init)
ALTER TABLE account
    MODIFY COLUMN account_type VARCHAR(20) NOT NULL;

ALTER TABLE customer
    MODIFY COLUMN role ENUM('ADMIN','TELLER','CUSTOMER') NOT NULL;
