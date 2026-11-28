package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

@SpringBootTest(properties = "fundoo.web-origin=http://localhost:5173")
class RegistrationCorsTests {

    @Autowired
    @Qualifier("corsConfigurationSource")
    CorsConfigurationSource source;

    private CorsConfiguration policy(String path) {
        var request = new MockHttpServletRequest("OPTIONS", path);
        request.setServletPath(path);
        return source.getCorsConfiguration(request);
    }

    @Test
    void admitsLocalhost() throws Exception {
        assertEquals("http://localhost:5173", policy("/api/auth/register").checkOrigin("http://localhost:5173"));
    }

    @Test
    void admitsTheLoopbackIp() throws Exception {
        assertEquals("http://127.0.0.1:5173", policy("/api/auth/register").checkOrigin("http://127.0.0.1:5173"));
    }

    @Test
    void rejectsAnUnconfiguredOrigin() throws Exception {
        assertNull(policy("/api/auth/register").checkOrigin("https://other.example.test"));
    }

    @Test
    void allowsPostInARegistrationPreflight() throws Exception {
        assertTrue(policy("/api/auth/register").checkHttpMethod(HttpMethod.POST).contains(HttpMethod.POST));
    }

    @Test
    void doesNotApplyTheApiPolicyToOtherPaths() throws Exception {
        assertNull(policy("/outside-api"));
    }
}
