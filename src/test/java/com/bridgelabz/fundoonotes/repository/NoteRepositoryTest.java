/*
 * Checks owner-scoped note storage and ordering against the embedded database.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.*;
import com.bridgelabz.fundoonotes.model.Account;
import com.bridgelabz.fundoonotes.model.Note;
import com.bridgelabz.fundoonotes.repository.*;
import com.bridgelabz.fundoonotes.repository.AccountRepository;
import com.bridgelabz.fundoonotes.repository.NoteRepository;
import java.time.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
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

    @Nested
    @SpringBootTest
    @Transactional
    class ExistingNoteSearchRepositoryTests {

        @Autowired
        NoteRepository notes;

        @Autowired
        AccountRepository accounts;

        private Long account(String name) {
            // Exercise account and check the expected outcome.
            return accounts.save(new Account(name, name + "@example.test", "test-fixture-hash")).getId();
        }

        private Note save(Long owner, String title, String content) {
            // Exercise save and check the expected outcome.
            return notes.save(new Note(owner, title, content, "#FFFFFF", Instant.now()));
        }

        private Note onlyResult(Long owner, String pattern) {
            // Exercise only result and check the expected outcome.
            var found = notes.search(owner, false, false, pattern, null);
            assertEquals(1, found.size());
            return found.get(0);
        }

        @Test
        void matchesTitleIgnoringCase() throws Exception {
            // Exercise matches title ignoring case and check the expected outcome.
            var owner = account("one");
            var note = save(owner, "Weekly Agenda", "");
            assertEquals(note.getId(), onlyResult(owner, "%agenda%").getId());
        }

        @Test
        void matchesTheNoteContent() throws Exception {
            // Exercise matches the note content and check the expected outcome.
            var owner = account("one");
            var note = save(owner, "Title", "Review the agenda");
            assertEquals(note.getId(), onlyResult(owner, "%agenda%").getId());
        }

        @Test
        void doesNotReturnAnotherOwnersNotes() throws Exception {
            // Exercise does not return another owners notes and check the expected outcome.
            var owner = account("one");
            var other = account("two");
            save(other, "Weekly agenda", "");
            assertTrue(notes.search(owner, false, false, "%agenda%", null).isEmpty());
        }

        @Test
        void treatsEscapedPercentSignsAsLiteral() throws Exception {
            // Exercise treats escaped percent signs as literal and check the expected outcome.
            var owner = account("one");
            var note = save(owner, "100% complete", "");
            save(owner, "1000 complete", "");
            assertEquals(note.getId(), onlyResult(owner, "%100!%%").getId());
        }

        @Test
        void excludesArchivedNotesFromActiveResults() throws Exception {
            // Exercise excludes archived notes from active results and check the expected outcome.
            var owner = account("one");
            var note = save(owner, "Weekly agenda", "");
            note.changeArchived(true, Instant.now());
            assertTrue(notes.search(owner, false, false, "%agenda%", null).isEmpty());
            assertEquals(note.getId(), notes.search(owner, false, true, "%agenda%", null).get(0).getId());
        }
    }
}
