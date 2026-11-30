/*
 * Exercises bearer header behavior and checks the expected results for the
 * cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.security.BearerFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class BearerHeaderTests {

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
