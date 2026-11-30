/*
 * Tests note search behavior by checking that the repository saves and reads
 * records using the configured persistence layer.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Account;
import com.bridgelabz.fundoonotes.model.Note;
import com.bridgelabz.fundoonotes.repository.AccountRepository;
import com.bridgelabz.fundoonotes.repository.NoteRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class NoteSearchRepositoryTests {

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
