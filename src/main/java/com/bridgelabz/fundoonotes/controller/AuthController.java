/*
 * Maps account-related HTTP requests to authentication and account service
 * operations.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.dto.AuthDtos.*;
import com.bridgelabz.fundoonotes.security.BearerFilter;
import com.bridgelabz.fundoonotes.service.AuthAttemptGuard;
import com.bridgelabz.fundoonotes.service.AuthService;
import com.bridgelabz.fundoonotes.service.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static com.bridgelabz.fundoonotes.service.AuthAttemptGuard.Activity.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    private final TokenService tokens;
    private final AuthAttemptGuard attempts;

    public AuthController(AuthService auth, TokenService tokens, AuthAttemptGuard attempts) {
        // Store the values needed by the auth controller.
        this.auth = auth;
        this.tokens = tokens;
        this.attempts = attempts;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody Register request) {
        auth.register(request);
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody VerificationRequest request, HttpServletRequest client) {
        // Look up the remote addr used by this operation.
        attempts.protect(VERIFY_EMAIL, client.getRemoteAddr(), request.email(), () -> {
            if (request.token() != null) {
                auth.verify(request.token());
            } else if (request.email() == null || request.email().isBlank() || request.code() == null
                    || !auth.verifyCode(request.email(), request.code())) {
                throw invalidCode();
            }
            return null;
        });
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void resend(@Valid @RequestBody EmailRequest request) {
        auth.resendVerification(request.email());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody EmailRequest request) {
        auth.requestPasswordReset(request.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPassword request, HttpServletRequest client) {
        // Look up the remote addr used by this operation.
        attempts.protect(RESET_PASSWORD, client.getRemoteAddr(), request.email(), () -> {
            if (request.token() != null) {
                auth.resetPassword(request.token(), request.password());
            } else if (request.email() == null || request.email().isBlank() || request.code() == null
                    || !auth.resetWithCode(request.email(), request.code(), request.password())) {
                throw invalidCode();
            }
            return null;
        });
    }

    @PostMapping("/login")
    public Session login(@Valid @RequestBody Login request, HttpServletRequest client) {
        // Look up the remote addr used by this operation.
        return attempts.protect(SIGN_IN, client.getRemoteAddr(), request.email(), () -> auth.login(request));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        tokens.logout(BearerFilter.readToken(request));
    }

    @GetMapping("/me")
    public Profile profile(@AuthenticationPrincipal Long id) {
        return auth.profile(id);
    }

    private ResponseStatusException invalidCode() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This code is invalid, expired, or has been used. Request a new code if needed.");
    }
}
