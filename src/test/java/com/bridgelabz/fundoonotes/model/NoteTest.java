/*
 * Checks the persisted note fields, then exercises edits and timestamps.
 */
package com.bridgelabz.fundoonotes.model;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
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
}
