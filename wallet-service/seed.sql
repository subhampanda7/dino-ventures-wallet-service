CREATE DATABASE wallet_db;

\c wallet_db;

CREATE TABLE asset_type (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE account (
    id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(50) NOT NULL UNIQUE,
    account_type VARCHAR(20) NOT NULL,
    name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE wallet (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id),
    asset_type_id BIGINT NOT NULL REFERENCES asset_type(id),
    balance DECIMAL(19,4) NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(account_id, asset_type_id),
    CONSTRAINT positive_balance CHECK (balance >= 0)
);

CREATE TABLE ledger_entry (
    id BIGSERIAL PRIMARY KEY,
    transaction_id VARCHAR(100) NOT NULL,
    wallet_id BIGINT NOT NULL REFERENCES wallet(id),
    entry_type VARCHAR(10) NOT NULL,
    amount DECIMAL(19,4) NOT NULL,
    balance_after DECIMAL(19,4) NOT NULL,
    description VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE idempotency_key (
    id BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    response TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_ledger_transaction_id ON ledger_entry(transaction_id);
CREATE INDEX idx_ledger_wallet_id ON ledger_entry(wallet_id);
CREATE INDEX idx_wallet_account_asset ON wallet(account_id, asset_type_id);
CREATE INDEX idx_idempotency_key ON idempotency_key(idempotency_key);

INSERT INTO asset_type (code, name) VALUES 
    ('GOLD_COINS', 'Gold Coins'),
    ('DIAMONDS', 'Diamonds'),
    ('LOYALTY_POINTS', 'Loyalty Points');

INSERT INTO account (account_number, account_type, name) VALUES 
    ('SYS-TREASURY-001', 'SYSTEM', 'Treasury Account'),
    ('SYS-REVENUE-001', 'SYSTEM', 'Revenue Account'),
    ('USR-001', 'USER', 'Alice Johnson'),
    ('USR-002', 'USER', 'Bob Smith');

INSERT INTO wallet (account_id, asset_type_id, balance) VALUES 
    (1, 1, 1000000.0000),
    (1, 2, 500000.0000),
    (1, 3, 2000000.0000),
    (2, 1, 0.0000),
    (2, 2, 0.0000),
    (2, 3, 0.0000),
    (3, 1, 1000.0000),
    (3, 2, 50.0000),
    (3, 3, 500.0000),
    (4, 1, 2000.0000),
    (4, 2, 100.0000),
    (4, 3, 1000.0000);
