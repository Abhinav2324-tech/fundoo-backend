/*
 * Checks credentials, verified-account rules, session issuance, and profile lookup.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.AuthDtos.*;
import com.bridgelabz.fundoonotes.model.*;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import com.bridgelabz.fundoonotes.repository.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    private final AccountRepository accounts = mock(AccountRepository.class);

    private final PasswordEncoder passwords = mock(PasswordEncoder.class);

    private final TokenService tokens = mock(TokenService.class);

    private final AuthService service = new AuthService(accounts, passwords, tokens, mock(AccountMailer.class), mock(EmailCodeService.class));

    private void knownAccount() {
        // Only the fixture account's normalized address and password match.
        when(accounts.findByEmail("mira@example.com")).thenReturn(Optional.of(account));
        when(passwords.matches("long password", account.getPasswordHash())).thenReturn(true);
    }

    private Login credentials() {
        // Exercise the service's email normalization as well as authentication.
        return new Login(" MIRA@EXAMPLE.COM ", "long password");
    }

    @Test
    void rejectsAnUnknownAccount() {
        // Invalid credentials must produce an unauthorized response.
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> service.login(new Login("missing@example.com", "long password"))).getStatusCode().value());
    }

    @Test
    void rejectsUnverifiedAccounts() {
        // Require verification even when the supplied password matches.
        knownAccount();
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> service.login(credentials())).getStatusCode().value());
    }

    @Test
    void issuesSessionForVerifiedAccounts() {
        // Resolve the normalized email and issue a session for valid credentials.
        knownAccount();
        account.verify();
        when(tokens.issue(account, Purpose.SESSION, TokenService.SESSION_LIFETIME)).thenReturn("session");
        assertEquals("session", service.login(credentials()).token());
    }

    @Test
    void readsTheProfileForItsAccountId() {
        // Look up the active account and check public fields.
        when(accounts.findById(8L)).thenReturn(Optional.of(account));
        assertEquals("Mira", service.profile(8L).displayName());
    }

    @Test
    void rejectsProfileForAnUnknownAccount() {
        // An account that no longer exists cannot produce a profile.
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> service.profile(99L)).getStatusCode().value());
    }
}
