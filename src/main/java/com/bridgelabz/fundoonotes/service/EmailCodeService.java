package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class EmailCodeService {
    private static final Duration VALID_FOR = Duration.ofMinutes(10);
    private static final int MAX_FAILURES = 5;
    private final Clock clock;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final SecureRandom random = new SecureRandom();

    public EmailCodeService(Clock clock, JdbcTemplate jdbc, PasswordEncoder passwords) {
        this.clock = clock;
        this.jdbc = jdbc;
        this.passwords = passwords;
    }

    // AuthService holds the account row lock in the same transaction.
    public Optional<String> issue(Long accountId, Purpose purpose) {
        var now = now();
        var existing = find(accountId, purpose);
        if (existing.isPresent() && existing.get().resendAfter().isAfter(now)) {
            return Optional.empty();
        }
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        clear(accountId, purpose);
        jdbc.update("""
                INSERT INTO account_email_codes
                    (account_id, purpose, code_hash, expires_at, resend_after, failures)
                VALUES (?, ?, ?, ?, ?, 0)
                """, accountId, purpose.name(), passwords.encode(code), now.plus(VALID_FOR), now.plusMinutes(1));
        return Optional.of(code);
    }

    public boolean consume(Long accountId, Purpose purpose, String code) {
        var current = find(accountId, purpose).orElse(null);
        if (current == null || !current.expiresAt().isAfter(now()) || current.failures() >= MAX_FAILURES) {
            return false;
        }
        if (!passwords.matches(code, current.hash())) {
            jdbc.update("""
                    UPDATE account_email_codes SET failures = failures + 1
                    WHERE account_id = ? AND purpose = ?
                    """, accountId, purpose.name());
            return false;
        }
        clear(accountId, purpose);
        return true;
    }

    public void clear(Long accountId, Purpose purpose) {
        jdbc.update("DELETE FROM account_email_codes WHERE account_id = ? AND purpose = ?", accountId, purpose.name());
    }

    private Optional<Code> find(Long accountId, Purpose purpose) {
        return jdbc.query("""
                SELECT code_hash, expires_at, resend_after, failures
                FROM account_email_codes WHERE account_id = ? AND purpose = ?
                """, (rs, row) -> new Code(rs.getString("code_hash"), rs.getObject("expires_at", LocalDateTime.class),
                rs.getObject("resend_after", LocalDateTime.class), rs.getInt("failures")), accountId, purpose.name())
                .stream().findFirst();
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
    }

    private record Code(String hash, LocalDateTime expiresAt, LocalDateTime resendAfter, int failures) {}
}
