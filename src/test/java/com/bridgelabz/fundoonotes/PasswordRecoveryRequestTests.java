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
        factory.close();
    }

    @Test
    void acceptsAResetTokenAndValidPassword() throws Exception {
        assertTrue(validator.validate(new ResetPassword("test-token", "example-test-passphrase")).isEmpty());
    }

    @Test
    void requiresAResetToken() throws Exception {
        assertFalse(validator.validateProperty(new ResetPassword("", "example-test-passphrase"), "token").isEmpty());
    }

    @Test
    void rejectsAResetTokenOverTheMaximumLength() throws Exception {
        assertFalse(validator.validateProperty(new ResetPassword("t".repeat(129), "example-test-passphrase"), "token").isEmpty());
    }

    @Test
    void requiresAtLeastTwelveCharactersInTheNewPassword() throws Exception {
        assertFalse(validator.validateProperty(new ResetPassword("test-token", "x".repeat(11)), "password").isEmpty());
    }

    @Test
    void rejectsAPasswordOverSeventyTwoCharacters() throws Exception {
        assertFalse(validator.validateProperty(new ResetPassword("test-token", "x".repeat(73)), "password").isEmpty());
    }
}
