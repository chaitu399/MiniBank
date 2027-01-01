-- Safe to run many times: a table that already exists is left alone.

CREATE TABLE IF NOT EXISTS accounts (
    account_id  INT AUTO_INCREMENT PRIMARY KEY,
    holder_name VARCHAR(100)  NOT NULL,
    balance     DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_balance_not_negative CHECK (balance >= 0)
);

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id   INT AUTO_INCREMENT PRIMARY KEY,
    account_id       INT           NOT NULL,
    type             VARCHAR(20)   NOT NULL,
    amount           DECIMAL(15,2) NOT NULL,
    balance_after    DECIMAL(15,2) NOT NULL,
    other_account_id INT           NULL,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_account FOREIGN KEY (account_id) REFERENCES accounts (account_id),
    CONSTRAINT fk_other_account FOREIGN KEY (other_account_id) REFERENCES accounts (account_id),
    CONSTRAINT chk_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_type CHECK (type IN ('DEPOSIT', 'WITHDRAW', 'TRANSFER_IN', 'TRANSFER_OUT'))
);
