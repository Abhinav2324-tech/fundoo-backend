/*
 * Checks optional Redis-backed session revocation and offline behavior.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RevokedSessionCacheTest {

    private static final String KEY = "fundoo:revoked-session:test-digest";

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    private final ValueOperations<String, String> values = org.mockito.Mockito.mock(org.springframework.data.redis.core.ValueOperations.class);

    private final RevokedSessionCache cache = new RevokedSessionCache(redis, true);

    @Test
    void skipsLookupsWhenDisabled() {
        // A disabled cache must not make a Redis call.
        assertFalse(new RevokedSessionCache(redis, false).isRevoked("test-digest"));
        verifyNoInteractions(redis);
    }

    @Test
    void skipsWritesWhenDisabled() {
        // A disabled cache does not record session markers.
        new RevokedSessionCache(redis, false).remember("test-digest", Duration.ofMinutes(5));
        verifyNoInteractions(redis);
    }

    @Test
    void readsTheNamespacedRevocationKey() {
        // Look up the corresponding revocation marker in Redis.
        when(redis.hasKey(KEY)).thenReturn(true);
        assertTrue(cache.isRevoked("test-digest"));
    }

    @Test
    void fallsBackWhenRedisIsUnavailable() {
        // Return false when the optional cache is offline.
        when(redis.hasKey(KEY)).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("offline"));
        assertFalse(cache.isRevoked("test-digest"));
    }

    @Test
    void writesTheMarkerWithItsLifetime() {
        // Store the revocation marker for the requested interval.
        when(redis.opsForValue()).thenReturn(values);
        cache.remember("test-digest", Duration.ofMinutes(5));
        verify(values).set(KEY, "1", Duration.ofMinutes(5));
    }
}
