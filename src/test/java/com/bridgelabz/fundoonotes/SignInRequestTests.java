/*
 * Exercises sign in request behavior and checks the expected results for the
 * cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.dto.AuthDtos.EmailRequest;
import com.bridgelabz.fundoonotes.dto.AuthDtos.Login;
import org.junit.jupiter.api.Test;

class SignInRequestTests {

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
