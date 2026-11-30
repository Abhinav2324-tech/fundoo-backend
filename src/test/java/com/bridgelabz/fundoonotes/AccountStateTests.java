/*
 * Exercises account state behavior and checks the expected results for the
 * cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Account;
import org.junit.jupiter.api.Test;

class AccountStateTests {

    private final Account account = new Account("Mira", "mira@example.test", "test-fixture-hash");

    @Test
    void storesTheDisplayName() throws Exception {
        // Exercise stores the display name and check the expected outcome.
        assertEquals("Mira", account.getDisplayName());
    }

    @Test
    void storesTheEmail() throws Exception {
        // Exercise stores the email and check the expected outcome.
        assertEquals("mira@example.test", account.getEmail());
    }

    @Test
    void preservesTheProvidedPasswordHash() throws Exception {
        // Check that the code preserves the provided password hash.
        assertEquals("test-fixture-hash", account.getPasswordHash());
    }

    @Test
    void startsUnverified() throws Exception {
        // Exercise starts unverified and check the expected outcome.
        assertFalse(account.isVerified());
    }

    @Test
    void transitionsToVerified() throws Exception {
        // Exercise transitions to verified and check the expected outcome.
        account.verify();
        assertTrue(account.isVerified());
    }
}
