/*
 * Checks database lookups by token purpose, active window, and revocation.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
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

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.transaction.annotation.Transactional
class AccountTokenRepositoryTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private static final String DIGEST = "c".repeat(64);

    @org.springframework.beans.factory.annotation.Autowired
    private AccountRepository accounts;

    @org.springframework.beans.factory.annotation.Autowired
    private AccountTokenRepository tokens;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        // Persist the owning account and one token with a fixed expiry.
        accounts.saveAndFlush(account);
        tokens.saveAndFlush(new AccountToken(DIGEST, account, Purpose.SESSION, NOW.plusSeconds(60)));
    }

    @Test
    void findsTheOwnerOfAnActiveSession() {
        // Join the current session to the stored account identifier.
        assertEquals(account.getId(), tokens.findActiveOwner(DIGEST, Purpose.SESSION, NOW).orElseThrow());
    }

    @Test
    void ignoresSessionsAtTheExpiryBoundary() {
        // The expiry comparison is strict at the deadline.
        assertTrue(tokens.findActiveOwner(DIGEST, Purpose.SESSION, NOW.plusSeconds(60)).isEmpty());
    }

    @Test
    void doesNotConfuseTokenPurposes() {
        // The same digest cannot be used as a password reset and a session.
        assertTrue(tokens.findActiveOwner(DIGEST, Purpose.RESET, NOW).isEmpty());
    }

    @Test
    void findsTheConsumableRecord() {
        // Check the locked query can retrieve an active token and its account.
        assertEquals(account.getId(), tokens.findByDigestAndPurposeAndExpiresAtAfter(DIGEST, Purpose.SESSION, NOW).orElseThrow().getAccount().getId());
    }

    @Test
    void removesRevokedSession() {
        // Revoke the session and confirm the owner lookup disappears.
        tokens.revoke(DIGEST, Purpose.SESSION);
        assertTrue(tokens.findActiveOwner(DIGEST, Purpose.SESSION, NOW).isEmpty());
    }
}
