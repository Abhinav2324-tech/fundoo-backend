CREATE TABLE accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    display_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    verified BOOLEAN NOT NULL
);

CREATE TABLE account_tokens (
    digest CHAR(64) PRIMARY KEY,
    account_id BIGINT NOT NULL,
    purpose VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_account_token_account FOREIGN KEY (account_id) REFERENCES accounts(id)
);

CREATE INDEX idx_account_token_owner ON account_tokens (account_id, purpose);
CREATE INDEX idx_account_token_expiry ON account_tokens (expires_at);
