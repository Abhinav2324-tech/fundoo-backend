/*
 * Checks how legal and malformed authorization headers are read.
 */
package com.bridgelabz.fundoonotes.security;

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
}
