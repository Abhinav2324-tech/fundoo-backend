/*
 * Checks that time-sensitive operations use an uninterrupted UTC clock.
 */
package com.bridgelabz.fundoonotes.config;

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

class TimeConfigTest {

    @Test
    void usesUtc() {
        // Verify the configured zone is UTC.
        assertEquals(ZoneOffset.UTC, new TimeConfig().applicationClock().getZone());
    }

    @Test
    void returnsCurrentTime() {
        // Bracket the application time with system instants.
        var before = Instant.now();
        var actual = new TimeConfig().applicationClock().instant();
        assertFalse(actual.isBefore(before));
        assertFalse(actual.isAfter(Instant.now()));
    }

    @Test
    void keepsItsInstantWhenViewedInAnotherZone() {
        // Apply a different zone to the same clock and compare epoch time.
        var utc = new TimeConfig().applicationClock();
        var before = utc.instant();
        var zoned = utc.withZone(ZoneOffset.ofHours(5)).instant();
        assertFalse(zoned.isBefore(before));
        assertFalse(zoned.isAfter(utc.instant()));
    }

    @Test
    void reportsEpochMilliseconds() {
        // Check the clock can supply millisecond timestamps.
        var clock = new TimeConfig().applicationClock();
        assertTrue(Math.abs(clock.millis() - System.currentTimeMillis()) < 1000);
    }

    @Test
    void exposesUtcDateBoundary() {
        // Resolve an instant around midnight using the configured zone.
        var fixed = Clock.fixed(Instant.parse("2026-01-01T00:01:00Z"), new TimeConfig().applicationClock().getZone());
        assertEquals(LocalDate.parse("2026-01-01"), LocalDate.now(fixed));
    }
}
