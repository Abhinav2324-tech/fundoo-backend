/*
 * Creates and verifies tokens used by the Fundoo authentication flow.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.model.Account;
import com.bridgelabz.fundoonotes.model.AccountToken;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import com.bridgelabz.fundoonotes.repository.AccountRepository;
import com.bridgelabz.fundoonotes.repository.AccountTokenRepository;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TokenService {
    public static final Duration SESSION_LIFETIME = Duration.ofHours(12);
    private static final Pattern TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;
    private final AccountTokenRepository tokens;

    private final AccountRepository accounts;

    private final RevokedSessionCache revokedSessions;

    public TokenService(Clock clock, AccountTokenRepository tokens, AccountRepository accounts,
                        RevokedSessionCache revokedSessions) {
        // Store the values needed by the token service.
        this.revokedSessions = revokedSessions;
        this.clock = clock;
        this.tokens = tokens;
        this.accounts = accounts;
    }

    @Transactional
    public String issue(Account account, Purpose purpose, Duration lifetime) {
        // Look up the URL encoder used by this operation.
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        // Persist the record so later requests can read the change.
        tokens.save(new AccountToken(digest(token), account, purpose, clock.instant().plus(lifetime)));
        return token;
    }

    @Transactional(readOnly = true)
    public Optional<Long> authenticate(String token) {
        // Look up the active owner used by this operation.
        if (!validFormat(token)) {
            return Optional.empty();
        }
        String digest = digest(token);
        if (revokedSessions.isRevoked(digest)) {
            return Optional.empty();
        }
        return tokens.findActiveOwner(digest, Purpose.SESSION, clock.instant());
    }

    @Transactional
    public Account consume(String token, Purpose purpose) {
        // Validate the token and apply the operation that consumes it.
        if (!validFormat(token)) {
            throw invalidToken();
        }
        String digest = digest(token);
        Long owner = tokens.findActiveOwner(digest, purpose, clock.instant()).orElseThrow(this::invalidToken);
        Account account = accounts.findByIdForUpdate(owner).orElseThrow(this::invalidToken);
        AccountToken entry = tokens.findByDigestAndPurposeAndExpiresAtAfter(digest, purpose, clock.instant())
                .orElseThrow(this::invalidToken);
        // Remove the selected record from storage.
        tokens.delete(entry);
        return account;
    }

    @Transactional
    public void logout(String token) {
        if (validFormat(token)) {
            String digest = digest(token);
            if (tokens.revoke(digest, Purpose.SESSION) > 0) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        // Defer session state changes that depend on the database transaction succeeding.
                        revokedSessions.remember(digest, SESSION_LIFETIME);
                    }
                });
            }
        }
    }

    @Transactional
    public void revokePasswordResetAndSessions(Long accountId) {
        // Clear outstanding recovery tokens and sessions for the account.
        tokens.revokeForAccount(accountId, List.of(Purpose.RESET, Purpose.SESSION));
    }

    private boolean validFormat(String token) {
        return token != null && TOKEN_FORMAT.matcher(token).matches();
    }

    private String digest(String token) {
        // Derive the digest used when storing or checking a token value.
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 must be available", exception);
        }
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "This link is invalid or has expired.");
    }
}
