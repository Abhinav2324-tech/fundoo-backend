package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.dto.NoteDtos.Action;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Status;
import com.bridgelabz.fundoonotes.dto.NoteDtos.View;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Write;
import com.bridgelabz.fundoonotes.model.Note;
import com.bridgelabz.fundoonotes.repository.NoteRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NoteService {
    private static final Logger LOG = LoggerFactory.getLogger(NoteService.class);
    private static final String DEFAULT_COLOR = "#FFFFFF";
    private final NoteRepository notes;
    private final Clock clock;

    private final LabelService labels;

    public NoteService(NoteRepository notes, Clock clock, LabelService labels) {
        this.labels = labels;
        this.notes = notes;
        this.clock = clock;
    }

    @Transactional
    public View create(Long owner, Write write) {
        String title = title(write);
        String content = content(write);
        validateText(title, content);
        Note note = notes.save(new Note(owner, title, content, color(write, DEFAULT_COLOR), clock.instant()));
        LOG.info("Created note {} for account {}", note.getId(), owner);
        return view(note);
    }

    @Transactional(readOnly = true)
    public View get(Long owner, Long id) {
        return notes.findByIdAndOwnerId(id, owner).map(this::view).orElseThrow(this::notFound);
    }

    @Transactional(readOnly = true)
    public List<View> list(Long owner, Status status, String query, Long labelId) {
        if (labelId != null || (query != null && !query.isBlank())) {
            Boolean archived = status == Status.TRASHED ? null : status == Status.ARCHIVED;
            String pattern = query == null ? "%" : searchPattern(query.strip());
            return notes.search(owner, status == Status.TRASHED, archived, pattern, labelId)
                    .stream().map(this::view).toList();
        }
        List<Note> results = status == Status.TRASHED
                ? notes.findByOwnerIdAndTrashedTrueOrderByUpdatedAtDescIdDesc(owner)
                : notes.findByOwnerIdAndTrashedAndArchivedOrderByPinnedDescUpdatedAtDescIdDesc(
                        owner, false, status == Status.ARCHIVED);
        return results.stream().map(this::view).toList();
    }

    @Transactional
    public View update(Long owner, Long id, Write write) {
        Note note = ownedNoteForUpdate(owner, id);
        if (note.isTrashed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Restore this note before editing it.");
        }
        String title = title(write);
        String content = content(write);
        validateText(title, content);
        note.edit(title, content, color(write, note.getColor()), clock.instant());
        return view(note);
    }

    @Transactional
    public View changeState(Long owner, Long id, Action action) {
        Note note = ownedNoteForUpdate(owner, id);
        if (note.isTrashed() && action != Action.RESTORE && action != Action.TRASH) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Restore this note before organizing it.");
        }
        var now = clock.instant();
        switch (action) {
            case PIN -> {
                if (note.isArchived()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Unarchive this note before pinning it.");
                }
                note.changePinned(true, now);
            }
            case UNPIN -> note.changePinned(false, now);
            case ARCHIVE -> note.changeArchived(true, now);
            case UNARCHIVE -> note.changeArchived(false, now);
            case TRASH -> note.changeTrashed(true, now);
            case RESTORE -> note.changeTrashed(false, now);
        }
        return view(note);
    }

    @Transactional
    public void permanentlyDelete(Long owner, Long id) {
        Note note = ownedNoteForUpdate(owner, id);
        if (!note.isTrashed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Move this note to trash before deleting it.");
        }
        notes.delete(note);
    }

    @Transactional
    public View assignLabels(Long owner, Long id, Set<Long> labelIds) {
        Note note = ownedNoteForUpdate(owner, id);
        if (note.isTrashed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Restore this note before changing its labels.");
        }
        note.assignLabels(labels.resolveForAssignment(owner, labelIds), clock.instant());
        return view(note);
    }

    @Transactional(readOnly = true)
    public List<View> reminders(Long owner) {
        return notes.findByOwnerIdAndTrashedFalseAndReminderAtIsNotNullOrderByReminderAtAscIdAsc(owner)
                .stream().map(this::view).toList();
    }

    @Transactional
    public View setReminder(Long owner, Long id, Instant at) {
        Note note = ownedNoteForUpdate(owner, id);
        if (note.isTrashed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Restore this note before setting a reminder.");
        }
        Instant now = clock.instant();
        if (at != null && !at.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a reminder time in the future.");
        }
        note.scheduleReminder(at, at == null ? null : UUID.randomUUID().toString(), now);
        return view(note);
    }

    private String searchPattern(String query) {
        String escaped = query.toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }

    private Note ownedNoteForUpdate(Long owner, Long id) {
        return notes.findForUpdate(id, owner).orElseThrow(this::notFound);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found.");
    }

    private View view(Note note) {
        return new View(note.getId(), note.getTitle(), note.getContent(), note.getColor(), note.isPinned(),
                note.isArchived(), note.isTrashed(), note.getCreatedAt(), note.getUpdatedAt(),
                note.getLabels().stream().map(labels::view)
                        .sorted(Comparator.comparing(com.bridgelabz.fundoonotes.dto.LabelDtos.View::name,
                                String.CASE_INSENSITIVE_ORDER)).toList(), note.getReminderAt(), note.getReminderSentAt());
    }

    private String title(Write write) {
        return write.title() == null ? "" : write.title().strip();
    }

    private String content(Write write) {
        return write.content() == null ? "" : write.content();
    }

    private String color(Write write, String fallback) {
        return write.color() == null ? fallback : write.color().toUpperCase(Locale.ROOT);
    }

    private void validateText(String title, String content) {
        if (title.isBlank() && content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a note title or some content.");
        }
    }
}
