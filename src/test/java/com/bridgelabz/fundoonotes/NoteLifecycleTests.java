/*
 * Exercises note lifecycle behavior and checks the expected results for the
 * cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Note;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NoteLifecycleTests {

    private static final Instant CREATED = Instant.parse("2026-01-01T08:00:00Z");
    private static final Instant LATER = CREATED.plusSeconds(60);
    private final Note note = new Note(7L, "Title", "Text", "#FFCCDD", CREATED);

    @Test
    void pinsAnActiveNote() throws Exception {
        // Exercise pins an active note and check the expected outcome.
        note.changePinned(true, LATER);
        assertTrue(note.isPinned());
        assertEquals(LATER, note.getUpdatedAt());
    }

    @Test
    void clearsThePinOnArchive() throws Exception {
        // Exercise clears the pin on archive and check the expected outcome.
        note.changePinned(true, CREATED);
        note.changeArchived(true, LATER);
        assertTrue(note.isArchived());
        assertFalse(note.isPinned());
    }

    @Test
    void clearsArchiveStatusWhenUnarchived() throws Exception {
        // Exercise clears archive status when unarchived and check the expected outcome.
        note.changeArchived(true, CREATED);
        note.changeArchived(false, LATER);
        assertFalse(note.isArchived());
    }

    @Test
    void retainsThePinThroughTrashAndRestore() throws Exception {
        // Exercise retains the pin through trash and restore and check the expected outcome.
        note.changePinned(true, CREATED);
        note.changeTrashed(true, CREATED);
        assertTrue(note.isTrashed());
        note.changeTrashed(false, LATER);
        assertTrue(note.isPinned());
    }

    @Test
    void restoresTheNoteFromTrash() throws Exception {
        // Exercise restores the note from trash and check the expected outcome.
        note.changeTrashed(true, CREATED);
        note.changeTrashed(false, LATER);
        assertFalse(note.isTrashed());
        assertEquals(LATER, note.getUpdatedAt());
    }
}
