/*
 * Coordinates scheduling and state changes for Fundoo note reminders.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.model.Account;
import com.bridgelabz.fundoonotes.repository.AccountRepository;
import com.bridgelabz.fundoonotes.repository.NoteRepository;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReminderService {
    private static final Logger LOG = LoggerFactory.getLogger(ReminderService.class);
    private final NoteRepository notes;
    private final AccountRepository accounts;
    private final AccountMailer mail;
    private final Clock clock;

    public record DueReminder(Long noteId, String key) {}

    public ReminderService(NoteRepository notes, AccountRepository accounts, AccountMailer mail, Clock clock) {
        // Store the values needed by the reminder service.
        this.notes = notes;
        this.accounts = accounts;
        this.mail = mail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DueReminder> due() {
        // Find reminders whose timing and current state make them ready for processing.
        return notes.findDueReminders(clock.instant(), PageRequest.of(0, 100)).stream()
                .map(note -> new DueReminder(note.getId(), note.getReminderKey())).toList();
    }

    @Transactional
    public void deliver(Long noteId, String key) {
        // Check the reminder's current state before delivering it.
        var now = clock.instant();
        notes.findReminderForUpdate(noteId, key).filter(note -> note.isReminderDue(now)).ifPresent(note -> {
            Account owner = accounts.findById(note.getOwnerId()).orElseThrow();
            try {
                mail.sendReminder(owner.getEmail(), note.getTitle());
                note.markReminderSent(now);
            } catch (ResponseStatusException failure) {
                note.deferReminder(now.plusSeconds(300));
                LOG.warn("Reminder delivery failed for note {}. The job will retry.", noteId);
            }
        });
    }
}
