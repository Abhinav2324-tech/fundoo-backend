/*
 * Tracks authentication attempts and applies the configured limits to
 * repeated requests.
 */
package com.bridgelabz.fundoonotes.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthAttemptGuard {
    public enum Activity {
        SIGN_IN("sign-in"), VERIFY_EMAIL("email verification"), RESET_PASSWORD("password reset");
        private final String description;
        Activity(String description) { this.description = description; }
    }

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int ALERT_AFTER = 5;
    private static final int LIMIT = 10;
    private static final int MAX_TRACKED = 10_000;

    private final Map<Key, Attempts> attempts = new LinkedHashMap<>();
    private final Clock clock;
    private final AccountMailer mail;

    public AuthAttemptGuard(Clock clock, AccountMailer mail) {
        // Store the values needed by the auth attempt guard.
        this.clock = clock;
        this.mail = mail;
    }

    public <T> T protect(Activity activity, String source, String email, Supplier<T> action) {
        // Run this authentication action under the limits tracked for its attempt key.
        String account = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        Attempts bucket = start(new Key(activity, source, account));
        boolean failed = false;
        try {
            return action.get();
        } catch (ResponseStatusException failure) {
            failed = failure.getStatusCode() == HttpStatus.UNAUTHORIZED || failure.getStatusCode() == HttpStatus.BAD_REQUEST;
            throw failure;
        } finally {
            if (finish(activity, source, bucket, failed)) {
                mail.sendSecurityAlert(activity.description, source, ALERT_AFTER, WINDOW.toMinutes());
            }
        }
    }

    private synchronized Attempts start(Key key) {
        // Check the tracked attempt state before allowing another action.
        Attempts bucket = bucketFor(key, clock.instant());
        if (bucket.failures + bucket.inFlight >= LIMIT) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Try again later.");
        }
        bucket.inFlight++;
        return bucket;
    }

    private Attempts bucketFor(Key key, Instant now) {
        // Resolve the attempt bucket that belongs to this request key.
        Attempts bucket = attempts.get(key);
        if (bucket == null || !bucket.expiresAt.isAfter(now)) {
            if (attempts.size() >= MAX_TRACKED) {
                attempts.values().removeIf(item -> !item.expiresAt.isAfter(now));
                if (attempts.size() >= MAX_TRACKED) {
                    attempts.remove(attempts.keySet().iterator().next());
                }
            }
            bucket = new Attempts(now.plus(WINDOW));
            attempts.put(key, bucket);
        }
        return bucket;
    }

    private synchronized boolean finish(Activity activity, String source, Attempts bucket, boolean failed) {
        // Record the outcome so subsequent requests can use the updated attempt state.
        bucket.inFlight--;
        if (!failed) return false;
        bucket.failures++;
        Attempts sourceBucket = bucketFor(new Key(activity, source, null), clock.instant());
        return ++sourceBucket.failures == ALERT_AFTER;
    }

    private record Key(Activity activity, String source, String account) {}

    private static final class Attempts {
        private final Instant expiresAt;
        private int failures;
        private int inFlight;
        private Attempts(Instant expiresAt) { this.expiresAt = expiresAt; }
    }
}
