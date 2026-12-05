/*
 * Checks the persisted note fields, then exercises edits and timestamps.
 */
package com.bridgelabz.fundoonotes.model;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.Note;
import java.time.*;
import java.time.Instant;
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

class NoteTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final Note note = new Note(7L, "Roadmap", "Draft", "#FFFFFF", NOW);

    @Test
    void keepsTheOwnerIdentity() {
        // A note belongs to the account that created it.
        assertEquals(7L, note.getOwnerId());
    }

    @Test
    void storesTheSuppliedContent() {
        // Read the title, note text, and background after construction.
        assertEquals("Roadmap", note.getTitle());
        assertEquals("Draft", note.getContent());
        assertEquals("#FFFFFF", note.getColor());
    }

    @Test
    void startsWithoutArchivePinOrTrash() {
        // New notes start in the normal unpinned workspace.
        assertFalse(note.isPinned());
        assertFalse(note.isArchived());
        assertFalse(note.isTrashed());
    }

    @Test
    void appliesAnEditWithoutChangingCreationTime() {
        // Update the editable fields while preserving the note's original date.
        note.edit("Updated", "Next steps", "#EEDDFF", NOW.plusSeconds(60));
        assertEquals("Updated", note.getTitle());
        assertEquals(NOW, note.getCreatedAt());
    }

    @Test
    void updatesTheModificationTime() {
        // The last-change timestamp tracks the supplied edit clock.
        note.edit("Updated", "Next steps", "#EEDDFF", NOW.plusSeconds(60));
        assertEquals(NOW.plusSeconds(60), note.getUpdatedAt());
    }

    @Nested
    class ExistingNoteLifecycleTests {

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
}
