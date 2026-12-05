/*
 * Checks password encoding and browser cross-origin configuration.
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

class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    private org.springframework.web.cors.CorsConfiguration rules() {
        // Resolve the effective CORS rule on an API path.
        var request = new MockHttpServletRequest("OPTIONS", "/api/auth/register");
        return config.corsConfigurationSource("http://localhost:5173/").getCorsConfiguration(request);
    }

    @Test
    void checksAnEncodedPassword() {
        // Encode the password before checking a correct login.
        var encoder = config.passwords();
        var hash = encoder.encode("test password");
        assertNotEquals("test password", hash);
        assertTrue(encoder.matches("test password", hash));
    }

    @Test
    void rejectsADifferentPassword() {
        // An encoded password must not match a different value.
        var encoder = config.passwords();
        assertFalse(encoder.matches("wrong password", encoder.encode("test password")));
    }

    @Test
    void acceptsConfiguredOrigin() {
        // Remove the trailing slash from the configured trusted origin.
        assertEquals(List.of("http://localhost:5173"), rules().getAllowedOrigins());
    }

    @Test
    void supportsAuthenticatedRequestsWithJson() {
        // Browser requests can send bearer credentials and JSON headers.
        assertTrue(rules().getAllowedHeaders().containsAll(List.of("Authorization", "Content-Type")));
    }

    @Test
    void handlesPreflightAndUpdateMethods() {
        // Check API methods used by account and notes pages are configured.
        assertTrue(rules().getAllowedMethods().containsAll(List.of("OPTIONS", "POST")));
    }
}
