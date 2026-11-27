package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.dto.NoteDtos.View;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Write;
import com.bridgelabz.fundoonotes.model.Note;
import com.bridgelabz.fundoonotes.repository.NoteRepository;
import java.time.Clock;
import java.util.List;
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

    public NoteService(NoteRepository notes, Clock clock) {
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
    public List<View> list(Long owner) {
        return notes.findByOwnerIdAndTrashedAndArchivedOrderByPinnedDescUpdatedAtDescIdDesc(owner, false, false)
                .stream().map(this::view).toList();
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

    private Note ownedNoteForUpdate(Long owner, Long id) {
        return notes.findForUpdate(id, owner).orElseThrow(this::notFound);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found.");
    }

    private View view(Note note) {
        return new View(note.getId(), note.getTitle(), note.getContent(), note.getColor(), note.isPinned(),
                note.isArchived(), note.isTrashed(), note.getCreatedAt(), note.getUpdatedAt());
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
