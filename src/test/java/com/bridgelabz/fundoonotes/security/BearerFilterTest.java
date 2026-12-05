/*
 * Checks how legal and malformed authorization headers are read.
 */
package com.bridgelabz.fundoonotes.security;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.security.BearerFilter;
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

class BearerFilterTest {

    private static MockHttpServletRequest request(String authorization) {
        // Build the HTTP request at the same boundary used by the filter.
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", authorization);
        return request;
    }

    @Test
    void ignoresAnAbsentHeader() {
        // Anonymous requests provide no bearer value.
        assertNull(BearerFilter.readToken(new MockHttpServletRequest()));
    }

    @Test
    void extractsTheBearerValue() {
        // Read the credential after its scheme and separator.
        assertEquals("example-value", BearerFilter.readToken(request("Bearer example-value")));
    }

    @Test
    void supportsSchemeCaseInsensitivity() {
        // Accept clients that spell the scheme in lowercase.
        assertEquals("example-value", BearerFilter.readToken(request("bearer example-value")));
    }

    @Test
    void ignoresUnsupportedSchemes() {
        // A different authorization scheme cannot be parsed as a session.
        assertNull(BearerFilter.readToken(request("Basic example-value")));
    }

    @Test
    void requiresASeparatorBetweenSchemeAndToken() {
        // Treat a malformed combined value as absent.
        assertNull(BearerFilter.readToken(request("Bearerexample-value")));
    }

    @Nested
    class ExistingBearerHeaderTests {

        private String token(String authorization) {
            // Exercise token and check the expected outcome.
            var request = new MockHttpServletRequest();
            request.addHeader("Authorization", authorization);
            return BearerFilter.readToken(request);
        }

        @Test
        void returnsNoTokenWithoutAuthorization() throws Exception {
            // Check that the code returns no token without authorization.
            assertNull(BearerFilter.readToken(new MockHttpServletRequest()));
        }

        @Test
        void returnsNoTokenForOtherSchemes() throws Exception {
            // Check that the code returns no token for other schemes.
            assertNull(token("Basic test-credentials"));
        }

        @Test
        void extractsABearerToken() throws Exception {
            // Exercise extracts a bearer token and check the expected outcome.
            assertEquals("token-value", token("Bearer token-value"));
        }

        @Test
        void recognizesACaseInsensitiveScheme() throws Exception {
            // Exercise recognizes a case insensitive scheme and check the expected outcome.
            assertEquals("token-value", token("bEaReR token-value"));
        }

        @Test
        void requiresASpaceBetweenSchemeAndValue() throws Exception {
            // Exercise requires a space between scheme and value and check the expected outcome.
            assertNull(token("Bearertoken-value"));
        }
    }
}
