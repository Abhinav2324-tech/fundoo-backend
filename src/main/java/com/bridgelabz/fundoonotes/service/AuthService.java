/*
 * Coordinates Fundoo account operations and applies the authentication rules
 * available in this use case.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.dto.AuthDtos.Login;
import com.bridgelabz.fundoonotes.dto.AuthDtos.Profile;
import com.bridgelabz.fundoonotes.dto.AuthDtos.Register;
import com.bridgelabz.fundoonotes.dto.AuthDtos.Session;
import com.bridgelabz.fundoonotes.model.Account;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import com.bridgelabz.fundoonotes.repository.AccountRepository;
import java.nio.charset.StandardCharsets;

import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);
    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final TokenService tokens;
    private final AccountMailer mail;
    private final EmailCodeService codes;
    private final String dummyPassword;

    public AuthService(AccountRepository accounts, PasswordEncoder passwords, TokenService tokens,
                       AccountMailer mail, EmailCodeService codes) {
        // Store the values needed by the auth service.
        this.codes = codes;
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.mail = mail;
        this.dummyPassword = passwords.encode("unused-internal-password-hash");
    }

    @Transactional
    public void register(Register request) {
        // Check the registration input and prepare the account for persistence.
        String email = normalizeEmail(request.email());
        String hash = encodePassword(request.password());
        Account account;
        try {
            // Persist the record so later requests can read the change.
            account = accounts.saveAndFlush(new Account(request.displayName().strip(), email, hash));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already uses this email.");
        }
        sendVerification(account);
        LOG.info("Registered account {}", account.getId());
    }

    @Transactional
    public void resendVerification(String email) {
        // Look up the account and determine whether it is eligible for another verification message.
        accounts.findByEmail(normalizeEmail(email)).filter(account -> !account.isVerified())
                .ifPresent(this::sendVerification);
    }

    @Transactional
    public void verify(String token) {
        // Look up the ID used by this operation.
        Account account = tokens.consume(token, Purpose.VERIFICATION);
        account.verify();
        codes.clear(account.getId(), Purpose.VERIFICATION);
    }

    @Transactional
    public boolean verifyCode(String email, String code) {
        // Check the verification code before marking the account as verified.
        Account account = accounts.findByEmail(normalizeEmail(email)).orElse(null);
        if (account == null || account.isVerified() || !codes.consume(account.getId(), Purpose.VERIFICATION, code)) {
            return false;
        }
        account.verify();
        return true;
    }

    @Transactional
    public Session login(Login request) {
        // Look up the by email used by this operation.
        Account account = accounts.findByEmail(normalizeEmail(request.email())).orElse(null);
        String hash = account == null ? dummyPassword : account.getPasswordHash();
        if (!validPasswordLength(request.password()) || !passwords.matches(request.password(), hash) || account == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        if (!account.isVerified()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your email before signing in.");
        }
        String token = tokens.issue(account, Purpose.SESSION, TokenService.SESSION_LIFETIME);
        return new Session(token, TokenService.SESSION_LIFETIME.toSeconds(), toProfile(account));
    }

    @Transactional(readOnly = true)
    public Profile profile(Long id) {
        // Look up the by ID used by this operation.
        return accounts.findById(id).map(this::toProfile)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue."));
    }

    @Transactional
    public void requestPasswordReset(String email) {
        // Handle the reset request through the account's configured recovery flow.
        accounts.findByEmail(normalizeEmail(email)).filter(Account::isVerified).ifPresent(account -> {
            codes.issue(account.getId(), Purpose.RESET)
                    .ifPresent(code -> mail.sendPasswordReset(account.getEmail(), code));
        });
    }

    @Transactional
    public void resetPassword(String token, String password) {
        // Check the supplied recovery credentials before changing the stored password.
        String hash = encodePassword(password);
        Account account = tokens.consume(token, Purpose.RESET);
        codes.clear(account.getId(), Purpose.RESET);
        applyPassword(account, hash);
    }

    @Transactional
    public boolean resetWithCode(String email, String code, String password) {
        // Verify the recovery code before applying the replacement password.
        validatePasswordLength(password);
        Account account = accounts.findByEmail(normalizeEmail(email)).orElse(null);
        if (account == null || !account.isVerified() || !codes.consume(account.getId(), Purpose.RESET, code)) {
            return false;
        }
        applyPassword(account, passwords.encode(password));
        return true;
    }

    private void applyPassword(Account account, String hash) {
        // Write the encoded password and update the account's authentication state.
        account.changePassword(hash);
        tokens.revokePasswordResetAndSessions(account.getId());
    }

    private void sendVerification(Account account) {
        // Look up the ID used by this operation.
        codes.issue(account.getId(), Purpose.VERIFICATION)
                .ifPresent(code -> mail.sendVerification(account.getEmail(), code));
    }

    private String normalizeEmail(String email) {
        // Use a consistent form of the email address for account lookup.
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private String encodePassword(String password) {
        // Check the password requirements before passing the value to the encoder.
        validatePasswordLength(password);
        return passwords.encode(password);
    }

    private void validatePasswordLength(String password) {
        // Reject passwords that do not fit the accepted length bounds.
        if (!validPasswordLength(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a password of at most 72 UTF-8 bytes.");
        }
    }

    private boolean validPasswordLength(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    private Profile toProfile(Account account) {
        // Return the account fields exposed by the profile API.
        return new Profile(account.getId(), account.getDisplayName(), account.getEmail());
    }
}
