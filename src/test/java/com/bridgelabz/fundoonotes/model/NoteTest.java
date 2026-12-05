/*
 * Checks the persisted note fields, then exercises edits and timestamps.
 */
package com.bridgelabz.fundoonotes.model;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.model.Label;
import com.bridgelabz.fundoonotes.model.Note;
import java.time.*;
import java.time.Instant;
import java.util.*;
import java.util.List;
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
    class ExistingNoteLabelTests {

        private static final Instant CREATED = Instant.parse("2026-01-01T08:00:00Z");
        private static final Instant LATER = CREATED.plusSeconds(60);
        private final Note note = new Note(7L, "Title", "Text", "#FFCCDD", CREATED);

        @Test
        void startsWithNoLabels() throws Exception {
            // Exercise starts with no labels and check the expected outcome.
            assertTrue(note.getLabels().isEmpty());
        }

        @Test
        void addsTheSelectedLabels() throws Exception {
            // Exercise adds the selected labels and check the expected outcome.
            var work = new Label(7L, "Work");
            var home = new Label(7L, "Home");
            note.assignLabels(List.of(work, home), LATER);
            assertTrue(note.getLabels().containsAll(List.of(work, home)));
        }

        @Test
        void replacesPreviousAssignments() throws Exception {
            // Exercise replaces previous assignments and check the expected outcome.
            var work = new Label(7L, "Work");
            var home = new Label(7L, "Home");
            note.assignLabels(List.of(work), CREATED);
            note.assignLabels(List.of(home), LATER);
            assertEquals(java.util.Set.of(home), note.getLabels());
        }

        @Test
        void clearsAssignmentsWithAnEmptySelection() throws Exception {
            // Exercise clears assignments with an empty selection and check the expected outcome.
            note.assignLabels(List.of(new Label(7L, "Work")), CREATED);
            note.assignLabels(List.of(), LATER);
            assertTrue(note.getLabels().isEmpty());
        }

        @Test
        void updatesTheNoteTimestampWhenAssigningLabels() throws Exception {
            // Check that the code updates the note timestamp when assigning labels.
            note.assignLabels(List.of(new Label(7L, "Work")), LATER);
            assertEquals(LATER, note.getUpdatedAt());
        }
    }
}
