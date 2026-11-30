/*
 * Tests note behavior by checking that records keep their identity and copy
 * the supplied field values.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Note;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NoteRecordTests {

    private static final Instant CREATED = Instant.parse("2026-01-01T08:00:00Z");
    private static final Instant LATER = CREATED.plusSeconds(60);
    private final Note note = new Note(7L, "Title", "Text", "#FFCCDD", CREATED);

    @Test
    void retainsNoteOwnership() throws Exception {
        // Exercise retains note ownership and check the expected outcome.
        assertEquals(7L, note.getOwnerId());
    }

    @Test
    void recordsCreationAndInitialUpdateTimes() throws Exception {
        // Exercise records creation and initial update times and check the expected outcome.
        assertEquals(CREATED, note.getCreatedAt());
        assertEquals(CREATED, note.getUpdatedAt());
    }

    @Test
    void startsAsAnActiveUnpinnedNote() throws Exception {
        // Exercise starts as an active unpinned note and check the expected outcome.
        assertFalse(note.isArchived());
        assertFalse(note.isTrashed());
        assertFalse(note.isPinned());
    }

    @Test
    void updatesTitleContentAndColorTogether() throws Exception {
        // Check that the code updates title content and color together.
        note.edit("Edited", "New text", "#000000", LATER);
        assertEquals("Edited", note.getTitle());
        assertEquals("New text", note.getContent());
        assertEquals("#000000", note.getColor());
    }

    @Test
    void preservesCreationTimeWhenEdited() throws Exception {
        // Check that the code preserves creation time when edited.
        note.edit("Edited", "New text", "#000000", LATER);
        assertEquals(CREATED, note.getCreatedAt());
        assertEquals(LATER, note.getUpdatedAt());
    }
}
