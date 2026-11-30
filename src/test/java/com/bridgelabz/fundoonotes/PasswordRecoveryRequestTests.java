/*
 * Exercises password recovery request behavior and checks the expected
 * results for the cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.dto.AuthDtos.ResetPassword;
import org.junit.jupiter.api.Test;

class PasswordRecoveryRequestTests {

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
