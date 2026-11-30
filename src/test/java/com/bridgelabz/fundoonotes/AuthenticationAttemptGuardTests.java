/*
 * Exercises authentication attempt guard behavior and checks the expected
 * results for the cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static com.bridgelabz.fundoonotes.service.AuthAttemptGuard.Activity.*;
import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.service.AccountMailer;
import com.bridgelabz.fundoonotes.service.AuthAttemptGuard;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class AuthenticationAttemptGuardTests {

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
