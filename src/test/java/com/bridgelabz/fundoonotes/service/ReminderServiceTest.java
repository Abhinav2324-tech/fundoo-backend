/*
 * Checks reminder lookup, stale records, email dispatch, and delivery completion.
 */
package com.bridgelabz.fundoonotes.service;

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

class ReminderServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final Account account = new Account("Mira", "mira@example.com", "stored-hash");

    private static final String KEY = "7b445d07-1a59-498e-bb10-90b16efde223";

    private final Note note = new Note(7L, "Roadmap", "Draft", "#FFFFFF", NOW.minusSeconds(120));

    private final NoteRepository notes = mock(NoteRepository.class);

    private final AccountRepository accounts = mock(AccountRepository.class);

    private final AccountMailer mail = mock(AccountMailer.class);

    private final ReminderService service = new ReminderService(notes, accounts, mail, Clock.fixed(NOW, ZoneOffset.UTC));

    @org.junit.jupiter.api.BeforeEach
    void schedule() {
        // Set an identifier and a due timestamp for the fixture note.
        ReflectionTestUtils.setField(note, "id", 8L);
        note.scheduleReminder(NOW.minusSeconds(60), KEY, NOW.minusSeconds(120));
    }

    private void ready() {
        // Expose the due note and its owning account to delivery.
        when(notes.findReminderForUpdate(8L, KEY)).thenReturn(Optional.of(note));
        when(accounts.findById(7L)).thenReturn(Optional.of(account));
    }

    @Test
    void returnsNoRemindersWhenTheStoreIsEmpty() {
        // Resolve due reminders using the supplied clock even with no matches.
        assertTrue(service.due().isEmpty());
        verify(notes).findDueReminders(eq(NOW), any());
    }

    @Test
    void mapsDueRemindersToTheirIdentifiers() {
        // Convert a due note to a queue-ready identifier and key.
        when(notes.findDueReminders(eq(NOW), any())).thenReturn(List.of(note));
        assertEquals(List.of(new ReminderService.DueReminder(8L, KEY)), service.due());
    }

    @Test
    void ignoresAnUnknownReminder() {
        // A missing or replaced reminder must not send an email.
        service.deliver(8L, KEY);
        verifyNoInteractions(mail);
    }

    @Test
    void emailsTheOwnerAboutTheDueNote() {
        // Use the account's address and the stored title.
        ready();
        service.deliver(8L, KEY);
        verify(mail).sendReminder("mira@example.com", "Roadmap");
    }

    @Test
    void marksTheReminderAsDelivered() {
        // Record the exact completion time after successful delivery.
        ready();
        service.deliver(8L, KEY);
        assertEquals(NOW, note.getReminderSentAt());
    }
}
