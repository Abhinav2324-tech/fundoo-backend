/*
 * Checks normal execution, rejected credentials, notification, and account-scoped rate limits.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.service.AuthAttemptGuard.Activity;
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

class AuthAttemptGuardTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final AccountMailer mail = mock(AccountMailer.class);

    private final AuthAttemptGuard guard = new AuthAttemptGuard(Clock.fixed(NOW, ZoneOffset.UTC), mail);

    private void failSignIn() {
        // Submit a known rejected action without contacting the account system.
        guard.protect(Activity.SIGN_IN, "client", "mira@example.com", () -> {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED);
        });
    }

    @Test
    void returnsTheActionValue() {
        // Pass through a successful authentication result.
        assertEquals("session", guard.protect(Activity.SIGN_IN, "client", "mira@example.com", () -> "session"));
    }

    @Test
    void preservesCredentialFailures() {
        // Keep the original unauthorized outcome.
        assertEquals(401, assertThrows(ResponseStatusException.class, this::failSignIn).getStatusCode().value());
    }

    @Test
    void notifiesAfterFiveFailuresFromASource() {
        // Check the one notification issued after the configured threshold.
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThrows(ResponseStatusException.class, this::failSignIn);
        }
        verify(mail).sendSecurityAlert("sign-in", "client", 5, 15);
    }

    @Test
    void limitsRepeatedFailuresForOneAccount() {
        // Exercise the normal rate limit using a fixed clock.
        for (int attempt = 0; attempt < 10; attempt++) {
            assertThrows(ResponseStatusException.class, this::failSignIn);
        }
        assertEquals(429, assertThrows(ResponseStatusException.class, () -> guard.protect(Activity.SIGN_IN, "client", " MIRA@EXAMPLE.COM ", () -> "session")).getStatusCode().value());
    }

    @Test
    void keepsSeparateActivitiesIndependent() {
        // Sign-in failures do not count as email verification failures.
        for (int attempt = 0; attempt < 10; attempt++) {
            assertThrows(ResponseStatusException.class, this::failSignIn);
        }
        assertEquals("ok", guard.protect(Activity.VERIFY_EMAIL, "client", "mira@example.com", () -> "ok"));
    }
}
