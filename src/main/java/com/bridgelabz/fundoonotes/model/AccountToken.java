/*
 * Represents a token record associated with an account and the token's
 * lifecycle state.
 */
package com.bridgelabz.fundoonotes.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "account_tokens")
public class AccountToken {
    public enum Purpose { SESSION, VERIFICATION, RESET }

    @Id
    @Column(length = 64, columnDefinition = "char(64)")
    private String digest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Purpose purpose;

    @Column(nullable = false)
    private Instant expiresAt;

    protected AccountToken() {
    }

    public AccountToken(String digest, Account account, Purpose purpose, Instant expiresAt) {
        // Store the values needed by the account token.
        this.digest = digest;
        this.account = account;
        this.purpose = purpose;
        this.expiresAt = expiresAt;
    }

    public Account getAccount() { return account; }
}
