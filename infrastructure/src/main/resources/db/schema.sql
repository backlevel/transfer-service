CREATE TABLE IF NOT EXISTS accounts (
    id             BIGINT          NOT NULL AUTO_INCREMENT,
    account_number VARCHAR(20)     NOT NULL,
    owner_name     VARCHAR(50)     NOT NULL,
    balance        DECIMAL(19, 2)  NOT NULL DEFAULT 0.00,
    created_at     DATETIME        NOT NULL,
    deleted_at     DATETIME        NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_accounts_account_number (account_number),
    INDEX idx_accounts_deleted_at (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS transactions (
    id                    BIGINT          NOT NULL AUTO_INCREMENT,
    account_id            BIGINT          NOT NULL,
    type                  VARCHAR(20)     NOT NULL COMMENT 'DEPOSIT,WITHDRAWAL,TRANSFER_OUT,TRANSFER_IN',
    amount                DECIMAL(19, 2)  NOT NULL,
    fee                   DECIMAL(19, 2)  NOT NULL DEFAULT 0.00,
    balance_after         DECIMAL(19, 2)  NOT NULL,
    counterpart_account_id BIGINT         NULL,
    description           VARCHAR(255)    NULL,
    created_at            DATETIME        NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_transactions_account_id (account_id),
    INDEX idx_transactions_created_at (created_at),
    INDEX idx_transactions_type_account (type, account_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
