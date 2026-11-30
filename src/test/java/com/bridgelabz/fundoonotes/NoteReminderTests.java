/*
 * Exercises note reminder behavior and checks the expected results for the
 * cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.model.Note;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class NoteReminderTests {

    private static final Instant CREATED = Instant.parse("2026-01-01T08:00:00Z");
    private static final Instant LATER = CREATED.plusSeconds(60);
    private final Note note = new Note(7L, "Title", "Text", "#FFCCDD", CREATED);

    @Test
    void startsWithoutAScheduledReminder() throws Exception {
        // Exercise starts without a scheduled reminder and check the expected outcome.
        assertNull(note.getReminderAt());
        assertFalse(note.isReminderDue(LATER));
    }

    @Test
    void becomesDueAtTheScheduledTime() throws Exception {
        // Exercise becomes due at the scheduled time and check the expected outcome.
        note.scheduleReminder(LATER, "reminder", CREATED);
        assertFalse(note.isReminderDue(LATER.minusSeconds(1)));
        assertTrue(note.isReminderDue(LATER));
    }

    @Test
    void doesNotRedeliverAfterSending() throws Exception {
        // Exercise does not redeliver after sending and check the expected outcome.
        note.scheduleReminder(LATER, "reminder", CREATED);
        note.markReminderSent(LATER);
        assertEquals(LATER, note.getReminderSentAt());
        assertFalse(note.isReminderDue(LATER.plusSeconds(1)));
    }

    @Test
    void honorsTheRetryTime() throws Exception {
        // Exercise honors the retry time and check the expected outcome.
        note.scheduleReminder(LATER, "reminder", CREATED);
        note.deferReminder(LATER.plusSeconds(60));
        assertFalse(note.isReminderDue(LATER));
        assertTrue(note.isReminderDue(LATER.plusSeconds(60)));
    }

    @Test
    void suppressesRemindersForTrashedNotes() throws Exception {
        // Exercise suppresses reminders for trashed notes and check the expected outcome.
        note.scheduleReminder(LATER, "reminder", CREATED);
        note.changeTrashed(true, CREATED);
        assertFalse(note.isReminderDue(LATER));
    }
}
