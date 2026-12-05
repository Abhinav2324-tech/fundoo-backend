/*
 * Checks password encoding and browser cross-origin configuration.
 */
package com.bridgelabz.fundoonotes.config;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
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
        assertTrue(rules().getAllowedOrigins().contains("http://localhost:5173"));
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

    @Nested
    @SpringBootTest(properties = "fundoo.web-origin=http://localhost:5173")
    class ExistingRegistrationCorsTests {

        @Autowired
        @Qualifier("corsConfigurationSource")
        CorsConfigurationSource source;

        private CorsConfiguration policy(String path) {
            // Exercise policy and check the expected outcome.
            var request = new MockHttpServletRequest("OPTIONS", path);
            request.setServletPath(path);
            return source.getCorsConfiguration(request);
        }

        @Test
        void admitsLocalhost() throws Exception {
            // Exercise admits localhost and check the expected outcome.
            assertEquals("http://localhost:5173", policy("/api/auth/register").checkOrigin("http://localhost:5173"));
        }

        @Test
        void admitsTheLoopbackIp() throws Exception {
            // Exercise admits the loopback ip and check the expected outcome.
            assertEquals("http://127.0.0.1:5173", policy("/api/auth/register").checkOrigin("http://127.0.0.1:5173"));
        }

        @Test
        void rejectsAnUnconfiguredOrigin() throws Exception {
            // Check that the code rejects an unconfigured origin.
            assertNull(policy("/api/auth/register").checkOrigin("https://other.example.test"));
        }

        @Test
        void allowsPostInARegistrationPreflight() throws Exception {
            // Exercise allows post in a registration preflight and check the expected outcome.
            assertTrue(policy("/api/auth/register").checkHttpMethod(HttpMethod.POST).contains(HttpMethod.POST));
        }

        @Test
        void doesNotApplyTheApiPolicyToOtherPaths() throws Exception {
            // Exercise does not apply the API policy to other paths and check the expected outcome.
            assertNull(policy("/outside-api"));
        }
    }
}
