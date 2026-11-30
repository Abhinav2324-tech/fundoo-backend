/*
 * Exercises registration request behavior and checks the expected results
 * for the cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.dto.AuthDtos.Register;
import org.junit.jupiter.api.Test;

class RegistrationRequestTests {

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
