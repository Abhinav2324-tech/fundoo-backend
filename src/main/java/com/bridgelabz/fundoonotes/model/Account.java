/*
 * Maps a Fundoo user account and its stored authentication information to
 * the persistence layer.
 */
package com.bridgelabz.fundoonotes.model;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String displayName;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false)
    private boolean verified;

    protected Account() {
    }

    public Account(String displayName, String email, String passwordHash) {
        // Store the values needed by the account.
        this.displayName = displayName;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public Long getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isVerified() { return verified; }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void verify() {
        verified = true;
    }
}
