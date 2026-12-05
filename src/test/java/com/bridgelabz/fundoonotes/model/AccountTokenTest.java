/*
 * Checks the token's owner, purpose, digest, and expiry mapping.
 */
package com.bridgelabz.fundoonotes.model;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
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

class AccountTokenTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final AccountToken token = new AccountToken("digest", account, Purpose.SESSION, NOW.plusSeconds(60));

    @Test
    void associatesTheOwningAccount() {
        // A stored token retains the account passed by the service.
        assertSame(account, token.getAccount());
    }

    @Test
    void storesDigestForLookup() {
        // Inspect the persisted identifier used by the repository.
        assertEquals("digest", ReflectionTestUtils.getField(token, "digest"));
    }

    @Test
    void maintainsTheTokenPurpose() {
        // A session entry retains its own purpose instead of becoming a recovery link.
        assertEquals(Purpose.SESSION, ReflectionTestUtils.getField(token, "purpose"));
    }

    @Test
    void keepsTheSuppliedExpiration() {
        // The stored deadline matches the one computed by session issuance.
        assertEquals(NOW.plusSeconds(60), ReflectionTestUtils.getField(token, "expiresAt"));
    }

    @Test
    void distinguishesResetFromSessionTokens() {
        // Prepare a reset record and verify it stores a distinct purpose.
        var reset = new AccountToken("reset", account, Purpose.RESET, NOW.plusSeconds(60));
        assertEquals(Purpose.RESET, ReflectionTestUtils.getField(reset, "purpose"));
    }
}
