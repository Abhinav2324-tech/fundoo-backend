/*
 * Checks owner-scoped note storage and ordering against the embedded database.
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
class NoteRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    @org.springframework.beans.factory.annotation.Autowired
    private AccountRepository accounts;

    @org.springframework.beans.factory.annotation.Autowired
    private NoteRepository store;

    @org.junit.jupiter.api.BeforeEach
    void persistOwner() {
        // Provide a real foreign key for the transactional note fixture.
        accounts.saveAndFlush(account);
    }

    private Note add(Long ownerId, String title, Instant timestamp) {
        // Flush each row so repository checks consult the database.
        return store.saveAndFlush(new Note(ownerId, title, "", "#FFFFFF", timestamp));
    }

    @Test
    void generatesAnIdentifier() {
        // Flush the note and inspect its assigned identifier.
        assertNotNull(add(account.getId(), "Roadmap", NOW).getId());
    }

    @Test
    void findsTheNoteForItsOwner() {
        // Use the account and note IDs together to retrieve content.
        var note = add(account.getId(), "Roadmap", NOW);
        assertEquals("Roadmap", store.findByIdAndOwnerId(note.getId(), account.getId()).orElseThrow().getTitle());
    }

    @Test
    void deniesLookupForAnotherOwner() {
        // A different account cannot retrieve a note by guessing its ID.
        var note = add(account.getId(), "Roadmap", NOW);
        assertTrue(store.findByIdAndOwnerId(note.getId(), account.getId() + 1).isEmpty());
    }

    @Test
    void locksTheOwnedNoteForEditing() {
        // The update query must resolve the note owned by the current account.
        var note = add(account.getId(), "Roadmap", NOW);
        assertEquals(note.getId(), store.findForUpdate(note.getId(), account.getId()).orElseThrow().getId());
    }

    @Test
    void returnsTheLatestNoteFirst() {
        // The active notes query sorts by most recent modification.
        add(account.getId(), "First", NOW);
        add(account.getId(), "Second", NOW.plusSeconds(60));
        assertEquals(List.of("Second", "First"), store.findByOwnerIdAndTrashedAndArchivedOrderByPinnedDescUpdatedAtDescIdDesc(account.getId(), false, false).stream().map(Note::getTitle).toList());
    }
}
