USE bank;

ALTER TABLE customer
    ADD COLUMN password_hash VARCHAR(255) NULL
        COMMENT 'BCrypt hash; NULL allowed for console-only rows',
    ADD COLUMN role ENUM('CUSTOMER','ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    ADD COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD UNIQUE KEY uq_customer_email (email);

ALTER TABLE account
    ADD COLUMN created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX idx_tx_type ON `transaction` (tx_type);