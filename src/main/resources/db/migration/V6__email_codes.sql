/*
 * Creates storage used for email verification codes.
 */
-- Define the columns and constraints for the account_email_codes table.
CREATE TABLE account_email_codes (
    account_id BIGINT NOT NULL,
    purpose VARCHAR(20) NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    resend_after DATETIME(6) NOT NULL,
    failures INTEGER NOT NULL,
    PRIMARY KEY (account_id, purpose),
    CONSTRAINT fk_email_code_account FOREIGN KEY (account_id) REFERENCES accounts(id)
);
