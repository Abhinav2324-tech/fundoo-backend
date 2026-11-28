package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.security.BearerFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class BearerHeaderTests {

    private String token(String authorization) {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", authorization);
        return BearerFilter.readToken(request);
    }

    @Test
    void returnsNoTokenWithoutAuthorization() throws Exception {
        assertNull(BearerFilter.readToken(new MockHttpServletRequest()));
    }

    @Test
    void returnsNoTokenForOtherSchemes() throws Exception {
        assertNull(token("Basic test-credentials"));
    }

    @Test
    void extractsABearerToken() throws Exception {
        assertEquals("token-value", token("Bearer token-value"));
    }

    @Test
    void recognizesACaseInsensitiveScheme() throws Exception {
        assertEquals("token-value", token("bEaReR token-value"));
    }

    @Test
    void requiresASpaceBetweenSchemeAndValue() throws Exception {
        assertNull(token("Bearertoken-value"));
    }
}
