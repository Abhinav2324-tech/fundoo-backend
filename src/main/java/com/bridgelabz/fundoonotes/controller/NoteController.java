/*
 * Exposes HTTP operations for notes and delegates note processing to the
 * service layer.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.dto.LabelDtos.Assignment;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Reminder;
import com.bridgelabz.fundoonotes.dto.NoteDtos.StateChange;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Status;
import com.bridgelabz.fundoonotes.dto.NoteDtos.View;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Write;
import com.bridgelabz.fundoonotes.service.NoteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notes")
public class NoteController {
    private final NoteService notes;

    public NoteController(NoteService notes) {
        // Store the values needed by the note controller.
        this.notes = notes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public View create(@AuthenticationPrincipal Long owner, @Valid @RequestBody Write write) {
        return notes.create(owner, write);
    }

    @GetMapping
    public List<View> list(@AuthenticationPrincipal Long owner,
                           @RequestParam(defaultValue = "ACTIVE") Status status,
                           @RequestParam(name = "q", required = false) @Size(max = 200) String query,
                           @RequestParam(required = false) @Positive Long labelId) {
        return notes.list(owner, status, query, labelId);
    }

    @PatchMapping("/{id}/state")
    public View changeState(@AuthenticationPrincipal Long owner, @PathVariable Long id,
                            @Valid @RequestBody StateChange request) {
        return notes.changeState(owner, id, request.action());
    }

    @PutMapping("/{id}/labels")
    public View assignLabels(@AuthenticationPrincipal Long owner, @PathVariable Long id,
                             @Valid @RequestBody Assignment request) {
        return notes.assignLabels(owner, id, request.labelIds());
    }

    @GetMapping("/reminders")
    public List<View> reminders(@AuthenticationPrincipal Long owner) {
        return notes.reminders(owner);
    }

    @PutMapping("/{id}/reminder")
    public View setReminder(@AuthenticationPrincipal Long owner, @PathVariable Long id,
                            @Valid @RequestBody Reminder request) {
        return notes.setReminder(owner, id, request.at());
    }

    @DeleteMapping("/{id}/reminder")
    public View clearReminder(@AuthenticationPrincipal Long owner, @PathVariable Long id) {
        return notes.setReminder(owner, id, null);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void permanentlyDelete(@AuthenticationPrincipal Long owner, @PathVariable Long id) {
        notes.permanentlyDelete(owner, id);
    }

    @GetMapping("/{id}")
    public View get(@AuthenticationPrincipal Long owner, @PathVariable Long id) {
        return notes.get(owner, id);
    }

    @PutMapping("/{id}")
    public View update(@AuthenticationPrincipal Long owner, @PathVariable Long id, @Valid @RequestBody Write write) {
        return notes.update(owner, id, write);
    }
}
