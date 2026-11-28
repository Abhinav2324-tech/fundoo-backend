package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Label;
import com.bridgelabz.fundoonotes.model.Note;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class NoteLabelTests {

    private static final Instant CREATED = Instant.parse("2026-01-01T08:00:00Z");
    private static final Instant LATER = CREATED.plusSeconds(60);
    private final Note note = new Note(7L, "Title", "Text", "#FFCCDD", CREATED);

    @Test
    void startsWithNoLabels() throws Exception {
        assertTrue(note.getLabels().isEmpty());
    }

    @Test
    void addsTheSelectedLabels() throws Exception {
        var work = new Label(7L, "Work");
        var home = new Label(7L, "Home");
        note.assignLabels(List.of(work, home), LATER);
        assertTrue(note.getLabels().containsAll(List.of(work, home)));
    }

    @Test
    void replacesPreviousAssignments() throws Exception {
        var work = new Label(7L, "Work");
        var home = new Label(7L, "Home");
        note.assignLabels(List.of(work), CREATED);
        note.assignLabels(List.of(home), LATER);
        assertEquals(java.util.Set.of(home), note.getLabels());
    }

    @Test
    void clearsAssignmentsWithAnEmptySelection() throws Exception {
        note.assignLabels(List.of(new Label(7L, "Work")), CREATED);
        note.assignLabels(List.of(), LATER);
        assertTrue(note.getLabels().isEmpty());
    }

    @Test
    void updatesTheNoteTimestampWhenAssigningLabels() throws Exception {
        note.assignLabels(List.of(new Label(7L, "Work")), LATER);
        assertEquals(LATER, note.getUpdatedAt());
    }
}
