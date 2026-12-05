/*
 * Checks identity fields and changes to account verification and credentials.
 */
package com.bridgelabz.fundoonotes.model;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.Account;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    @Nested
    class ExistingAccountStateTests {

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
}
