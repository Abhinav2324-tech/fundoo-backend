/*
 * Checks identity fields and changes to account verification and credentials.
 */
package com.bridgelabz.fundoonotes.model;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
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

    @Test
    void preservesTheSubmittedDisplayName() {
        // Read back the name received by the account constructor.
        assertEquals("Mira", account.getDisplayName());
    }

    @Test
    void preservesTheAccountEmail() {
        // Read back the normalized email supplied for persistence.
        assertEquals("mira@example.com", account.getEmail());
    }

    @Test
    void keepsTheEncodedCredential() {
        // The account stores the credential representation provided by the service.
        assertEquals("stored-hash", account.getPasswordHash());
    }

    @Test
    void startsUnverified() {
        // A registered account must verify before signing in.
        assertFalse(account.isVerified());
    }

    @Test
    void canBeVerified() {
        // Apply the verification transition and check the updated state.
        account.verify();
        assertTrue(account.isVerified());
    }
}
