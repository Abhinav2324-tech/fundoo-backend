/*
 * Checks input validation and the account fields returned to API callers.
 */
package com.bridgelabz.fundoonotes.dto;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.AuthDtos.*;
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

class AuthDtosTest {

    private static jakarta.validation.ValidatorFactory factory;

    private static jakarta.validation.Validator validator;

    @org.junit.jupiter.api.BeforeAll
    static void openValidator() {
        // Share one validator factory across these contract checks.
        factory = jakarta.validation.Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @org.junit.jupiter.api.AfterAll
    static void closeValidator() {
        // Release validator resources after the final check.
        factory.close();
    }

    @Test
    void acceptsAccountRegistration() {
        // Validate a complete request before persistence.
        assertTrue(validator.validate(new Register("Mira", "mira@example.com", "long test password")).isEmpty());
    }

    @Test
    void rejectsMalformedEmail() {
        // A malformed address should produce a field validation error.
        assertTrue(validator.validate(new EmailRequest("invalid")).stream().anyMatch(v -> v.getPropertyPath().toString().equals("email")));
    }

    @Test
    void rejectsEmptyCredentials() {
        // A submitted sign-in password must be present.
        assertFalse(validator.validate(new Login("mira@example.com", "")).isEmpty());
    }

    @Test
    void exposesProfileDetails() {
        // The profile carries account identity and display fields.
        var profile = new Profile(7L, "Mira", "mira@example.com");
        assertEquals(7L, profile.id());
        assertEquals("Mira", profile.displayName());
        assertEquals("mira@example.com", profile.email());
    }

    @Test
    void preservesSessionLifetime() {
        // Expose the duration and profile next to the session credential.
        var profile = new Profile(7L, "Mira", "mira@example.com");
        var session = new Session("credential", 120, profile);
        assertEquals(120, session.expiresIn());
        assertSame(profile, session.user());
    }
}
