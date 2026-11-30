/*
 * Creates the accounts and token or session tables required by Fundoo
 * authentication.
 */
-- Define the columns and constraints for the accounts table.
CREATE TABLE accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    display_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    verified BOOLEAN NOT NULL
);

-- Define the columns and constraints for the account_tokens table.
CREATE TABLE account_tokens (
    digest CHAR(64) PRIMARY KEY,
    account_id BIGINT NOT NULL,
    purpose VARCHAR(20) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_account_token_account FOREIGN KEY (account_id) REFERENCES accounts(id)
);

-- Add the idx_account_token_owner index for the query pattern used by this feature.
CREATE INDEX idx_account_token_owner ON account_tokens (account_id, purpose);
-- Add the idx_account_token_expiry index for the query pattern used by this feature.
CREATE INDEX idx_account_token_expiry ON account_tokens (expires_at);
