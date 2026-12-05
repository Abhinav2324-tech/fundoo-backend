/*
 * Checks ownership and name ordering of labels in the embedded database.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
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
class LabelRepositoryTest {

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    @org.springframework.beans.factory.annotation.Autowired
    private AccountRepository accounts;

    @org.springframework.beans.factory.annotation.Autowired
    private LabelRepository store;

    @org.junit.jupiter.api.BeforeEach
    void createOwner() {
        // Use an existing account to satisfy the label owner relationship.
        accounts.saveAndFlush(account);
    }

    private Label add(String name) {
        // Flush the insert before exercising the lookup.
        return store.saveAndFlush(new Label(account.getId(), name));
    }

    @Test
    void assignsAnIdentifier() {
        // Store a label for an existing account and read its generated ID.
        assertNotNull(add("Work").getId());
    }

    @Test
    void sortsLabelsByNormalizedName() {
        // Ordering is case-insensitive because the query uses the name key.
        add("zulu");
        add("Alpha");
        assertEquals(List.of("Alpha", "zulu"), store.findByOwnerIdOrderByNameKeyAsc(account.getId()).stream().map(Label::getName).toList());
    }

    @Test
    void findsTheOwnedLabel() {
        // Check the owner-qualified lookup returns an existing label.
        var item = add("Work");
        assertEquals(item.getId(), store.findByOwnerIdAndId(account.getId(), item.getId()).orElseThrow().getId());
    }

    @Test
    void doesNotExposeAnotherOwnersLabel() {
        // Separate owners even if a label ID is known.
        var item = add("Work");
        assertTrue(store.findByOwnerIdAndId(account.getId() + 1, item.getId()).isEmpty());
    }

    @Test
    void findsTheAssignedSubset() {
        // Request one existing label and exclude another from results.
        var work = add("Work");
        add("Home");
        assertEquals(List.of(work.getId()), store.findByOwnerIdAndIdInOrderById(account.getId(), Set.of(work.getId())).stream().map(Label::getId).toList());
    }
}
