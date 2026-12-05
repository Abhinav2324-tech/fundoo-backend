/*
 * Checks input validation and the account fields returned to API callers.
 */
package com.bridgelabz.fundoonotes.dto;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.AuthDtos.*;
import com.bridgelabz.fundoonotes.dto.AuthDtos.EmailRequest;
import com.bridgelabz.fundoonotes.dto.AuthDtos.Login;
import com.bridgelabz.fundoonotes.dto.AuthDtos.Register;
import com.bridgelabz.fundoonotes.dto.AuthDtos.ResetPassword;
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

    @Nested
    class ExistingRegistrationRequestTests {

        private final jakarta.validation.ValidatorFactory factory =
                jakarta.validation.Validation.buildDefaultValidatorFactory();
        private final jakarta.validation.Validator validator = factory.getValidator();

        @org.junit.jupiter.api.AfterEach
        void closeValidator() {
            // Exercise close validator and check the expected outcome.
            factory.close();
        }

        @Test
        void acceptsACompleteRegistration() throws Exception {
            // Check that the code accepts a complete registration.
            assertTrue(validator.validate(new Register("Mira", "mira@example.test", "example-test-passphrase")).isEmpty());
        }

        @Test
        void requiresANonBlankDisplayName() throws Exception {
            // Exercise requires a non blank display name and check the expected outcome.
            assertFalse(validator.validateProperty(new Register(" ", "mira@example.test", "example-test-passphrase"), "displayName").isEmpty());
        }

        @Test
        void rejectsAnOverlongDisplayName() throws Exception {
            // Check that the code rejects an overlong display name.
            assertFalse(validator.validateProperty(new Register("M".repeat(101), "mira@example.test", "example-test-passphrase"), "displayName").isEmpty());
        }

        @Test
        void rejectsAnInvalidEmail() throws Exception {
            // Check that the code rejects an invalid email.
            assertFalse(validator.validateProperty(new Register("Mira", "invalid-email", "example-test-passphrase"), "email").isEmpty());
        }

        @Test
        void enforcesTheMinimumPasswordLength() throws Exception {
            // Exercise enforces the minimum password length and check the expected outcome.
            assertFalse(validator.validateProperty(new Register("Mira", "mira@example.test", "12345678901"), "password").isEmpty());
        }
    }

    @Nested
    class ExistingSignInRequestTests {

        private final jakarta.validation.ValidatorFactory factory =
                jakarta.validation.Validation.buildDefaultValidatorFactory();
        private final jakarta.validation.Validator validator = factory.getValidator();

        @org.junit.jupiter.api.AfterEach
        void closeValidator() {
            // Exercise close validator and check the expected outcome.
            factory.close();
        }

        @Test
        void acceptsValidCredentials() throws Exception {
            // Check that the code accepts valid credentials.
            assertTrue(validator.validate(new Login("mira@example.test", "example-test-passphrase")).isEmpty());
        }

        @Test
        void requiresTheSignInEmail() throws Exception {
            // Exercise requires the sign in email and check the expected outcome.
            assertFalse(validator.validateProperty(new Login("", "example-test-passphrase"), "email").isEmpty());
        }

        @Test
        void requiresTheSignInPassword() throws Exception {
            // Exercise requires the sign in password and check the expected outcome.
            assertFalse(validator.validateProperty(new Login("mira@example.test", " "), "password").isEmpty());
        }

        @Test
        void rejectsAnOverlongSignInPassword() throws Exception {
            // Check that the code rejects an overlong sign in password.
            assertFalse(validator.validateProperty(new Login("mira@example.test", "p".repeat(73)), "password").isEmpty());
        }

        @Test
        void validatesStandaloneEmailRequests() throws Exception {
            // Exercise validates standalone email requests and check the expected outcome.
            assertFalse(validator.validate(new EmailRequest("invalid-email")).isEmpty());
        }
    }

    @Nested
    class ExistingPasswordRecoveryRequestTests {

        private final jakarta.validation.ValidatorFactory factory =
                jakarta.validation.Validation.buildDefaultValidatorFactory();
        private final jakarta.validation.Validator validator = factory.getValidator();

        @org.junit.jupiter.api.AfterEach
        void closeValidator() {
            // Exercise close validator and check the expected outcome.
            factory.close();
        }

        @Test
        void acceptsAResetTokenAndValidPassword() throws Exception {
            // Check that the code accepts a reset token and valid password.
            assertTrue(validator.validate(new ResetPassword("test-token", "example-test-passphrase")).isEmpty());
        }

        @Test
        void requiresAResetToken() throws Exception {
            // Exercise requires a reset token and check the expected outcome.
            assertFalse(validator.validateProperty(new ResetPassword("", "example-test-passphrase"), "token").isEmpty());
        }

        @Test
        void rejectsAResetTokenOverTheMaximumLength() throws Exception {
            // Check that the code rejects a reset token over the maximum length.
            assertFalse(validator.validateProperty(new ResetPassword("t".repeat(129), "example-test-passphrase"), "token").isEmpty());
        }

        @Test
        void requiresAtLeastTwelveCharactersInTheNewPassword() throws Exception {
            // Exercise requires at least twelve characters in the new password and check the expected outcome.
            assertFalse(validator.validateProperty(new ResetPassword("test-token", "x".repeat(11)), "password").isEmpty());
        }

        @Test
        void rejectsAPasswordOverSeventyTwoCharacters() throws Exception {
            // Check that the code rejects a password over seventy two characters.
            assertFalse(validator.validateProperty(new ResetPassword("test-token", "x".repeat(73)), "password").isEmpty());
        }
    }
}
