package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Account;
import org.junit.jupiter.api.Test;

class AccountStateTests {

    private final Account account = new Account("Mira", "mira@example.test", "test-fixture-hash");

    @Test
    void storesTheDisplayName() throws Exception {
        assertEquals("Mira", account.getDisplayName());
    }

    @Test
    void storesTheEmail() throws Exception {
        assertEquals("mira@example.test", account.getEmail());
    }

    @Test
    void preservesTheProvidedPasswordHash() throws Exception {
        assertEquals("test-fixture-hash", account.getPasswordHash());
    }

    @Test
    void startsUnverified() throws Exception {
        assertFalse(account.isVerified());
    }

    @Test
    void transitionsToVerified() throws Exception {
        account.verify();
        assertTrue(account.isVerified());
    }
}
