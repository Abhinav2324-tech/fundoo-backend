/*
 * Checks session creation, lookup and validation against a fixed clock.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import com.bridgelabz.fundoonotes.repository.*;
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

class TokenServiceTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private final AccountTokenRepository tokens = mock(AccountTokenRepository.class);

    private final TokenService service = new TokenService(clock, tokens, mock(AccountRepository.class), mock(RevokedSessionCache.class));

    @Test
    void issuesOpaqueValuesOfExpectedLength() {
        // Issue a session identifier and check it was written to storage.
        var token = service.issue(account, Purpose.SESSION, Duration.ofMinutes(1));
        assertEquals(43, token.length());
        verify(tokens).save(any(AccountToken.class));
    }

    @Test
    void createsDifferentValuesForRepeatedIssuance() {
        // Two sessions for the same account receive independent credentials.
        assertNotEquals(service.issue(account, Purpose.SESSION, Duration.ofMinutes(1)), service.issue(account, Purpose.SESSION, Duration.ofMinutes(1)));
    }

    @Test
    void ignoresAnAbsentSession() {
        // Reject a missing session before querying persistence.
        assertTrue(service.authenticate(null).isEmpty());
        verifyNoInteractions(tokens);
    }

    @Test
    void looksUpAnActiveSessionAtTheCurrentTime() {
        // Use the injected clock when looking up a session owner.
        when(tokens.findActiveOwner(anyString(), eq(Purpose.SESSION), eq(NOW))).thenReturn(Optional.of(7L));
        assertEquals(Optional.of(7L), service.authenticate("a".repeat(43)));
    }

    @Test
    void doesNotConsumeAnInvalidVerificationValue() {
        // An invalid verification value cannot trigger a lookup or a delete.
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.consume("short", Purpose.VERIFICATION)).getStatusCode().value());
        verifyNoInteractions(tokens);
    }
}
