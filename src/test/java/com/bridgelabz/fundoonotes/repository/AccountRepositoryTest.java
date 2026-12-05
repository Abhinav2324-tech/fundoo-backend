/*
 * Checks account persistence and transaction-scoped lookups in the test database.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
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
class AccountRepositoryTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    @org.springframework.beans.factory.annotation.Autowired
    private AccountRepository accounts;

    @Test
    void assignsAnIdentityOnSave() {
        // Flush a new account and read the generated primary key.
        assertNotNull(accounts.saveAndFlush(account).getId());
    }

    @Test
    void looksUpAnExistingEmail() {
        // Find the account by the email stored at registration.
        accounts.saveAndFlush(account);
        assertEquals(account.getId(), accounts.findByEmail("mira@example.com").orElseThrow().getId());
    }

    @Test
    void returnsEmptyForAnUnknownEmail() {
        // Keep unrelated email queries empty.
        accounts.saveAndFlush(account);
        assertTrue(accounts.findByEmail("unknown@example.com").isEmpty());
    }

    @Test
    void enforcesUniqueEmail() {
        // The database must reject duplicate registrations.
        accounts.saveAndFlush(account);
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> accounts.saveAndFlush(new Account("Other", "mira@example.com", "other-hash")));
    }

    @Test
    void removesTheAccountById() {
        // Delete a stored account and check its primary key no longer resolves.
        accounts.saveAndFlush(account);
        accounts.deleteById(account.getId());
        accounts.flush();
        assertTrue(accounts.findById(account.getId()).isEmpty());
    }
}
