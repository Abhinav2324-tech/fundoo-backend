/*
 * Checks normal execution, rejected credentials, notification, and account-scoped rate limits.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.service.AccountMailer;
import com.bridgelabz.fundoonotes.service.AuthAttemptGuard.Activity;
import com.bridgelabz.fundoonotes.service.AuthAttemptGuard;
import java.time.*;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static com.bridgelabz.fundoonotes.service.AuthAttemptGuard.Activity.*;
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

    @Nested
    class ExistingAuthenticationAttemptGuardTests {

        private static final String ADMIN = "admin@example.test";
        private final TestMailSender mail = new TestMailSender();
        private final AccountMailer accountMailer =
                new AccountMailer(mail, "notes@example.test", "http://localhost:5173", ADMIN);
        private final AuthAttemptGuard guard =
                new AuthAttemptGuard(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), accountMailer);

        private long deliveries() {
            // Exercise deliveries and check the expected outcome.
            return mail.deliveries(ADMIN, "Fundoo Notes security alert");
        }

        private void reject(String email) {
            // Exercise reject and check the expected outcome.
            var failure = assertThrows(ResponseStatusException.class, () ->
                    guard.protect(SIGN_IN, "source", email, () -> {
                        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
                    }));
            assertEquals(HttpStatus.UNAUTHORIZED, failure.getStatusCode());
        }

        @Test
        void passesThroughSuccessfulAuthentication() throws Exception {
            // Exercise passes through successful authentication and check the expected outcome.
            assertEquals("ok", guard.protect(SIGN_IN, "source", "mira@example.test", () -> "ok"));
            assertEquals(0, deliveries());
        }

        @Test
        void doesNotAlertBeforeFiveFailures() throws Exception {
            // Exercise does not alert before five failures and check the expected outcome.
            for (int count = 0; count < 4; count++) {
                reject("mira@example.test");
            }
            assertEquals(0, deliveries());
        }

        @Test
        void sendsOneAdminAlertWhenThresholdIsReached() throws Exception {
            // Exercise sends one admin alert when threshold is reached and check the expected outcome.
            for (int count = 0; count < 6; count++) {
                reject("mira@example.test");
            }
            assertEquals(1, deliveries());
        }

        @Test
        void rateLimitsTheSameNormalizedAccountAfterTenFailures() throws Exception {
            // Exercise rate limits the same normalized account after ten failures and check the expected outcome.
            for (int count = 0; count < 10; count++) {
                reject("mira@example.test");
            }
            var failure = assertThrows(ResponseStatusException.class, () -> guard.protect(SIGN_IN, "source", " MIRA@example.test ", () -> "ok"));
            assertEquals(HttpStatus.TOO_MANY_REQUESTS, failure.getStatusCode());
        }

        @Test
        void keepsDifferentActivitiesIndependent() throws Exception {
            // Check that the code keeps different activities independent.
            for (int count = 0; count < 10; count++) {
                reject("mira@example.test");
            }
            assertEquals("ok", guard.protect(VERIFY_EMAIL, "source", "mira@example.test", () -> "ok"));
        }
    }
}
