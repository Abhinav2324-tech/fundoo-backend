/*
 * Checks email code issuance, cooldown, one-time use, and purpose separation.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import com.bridgelabz.fundoonotes.repository.*;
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

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.transaction.annotation.Transactional
class EmailCodeServiceTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    @org.springframework.beans.factory.annotation.Autowired
    private AccountRepository accounts;

    @org.springframework.beans.factory.annotation.Autowired
    private EmailCodeService service;

    @org.junit.jupiter.api.BeforeEach
    void createAccount() {
        // Run each code scenario with its own transactional account.
        accounts.saveAndFlush(account);
    }

    @Test
    void issuesSixDigits() {
        // Inspect the delivered code's public format.
        assertTrue(service.issue(account.getId(), Purpose.VERIFICATION).orElseThrow().matches("[0-9]{6}"));
    }

    @Test
    void suppressesAnImmediateResend() {
        // A freshly issued code starts a resend cooldown.
        service.issue(account.getId(), Purpose.VERIFICATION);
        assertTrue(service.issue(account.getId(), Purpose.VERIFICATION).isEmpty());
    }

    @Test
    void consumesAValidCodeOnce() {
        // Use the exact issued code and repeat to verify single use.
        var code = service.issue(account.getId(), Purpose.VERIFICATION).orElseThrow();
        assertTrue(service.consume(account.getId(), Purpose.VERIFICATION, code));
        assertFalse(service.consume(account.getId(), Purpose.VERIFICATION, code));
    }

    @Test
    void keepsResetAndVerificationSeparate() {
        // A verification code cannot be used to reset a password.
        var code = service.issue(account.getId(), Purpose.VERIFICATION).orElseThrow();
        assertFalse(service.consume(account.getId(), Purpose.RESET, code));
    }

    @Test
    void clearsAPendingCode() {
        // Removing a pending value makes it unusable.
        var code = service.issue(account.getId(), Purpose.VERIFICATION).orElseThrow();
        service.clear(account.getId(), Purpose.VERIFICATION);
        assertFalse(service.consume(account.getId(), Purpose.VERIFICATION, code));
    }
}
