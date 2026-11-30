/*
 * Coordinates submission and reporting for spreadsheet-based note imports.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.dto.ImportDtos.RowError;
import com.bridgelabz.fundoonotes.dto.ImportDtos.Status;
import com.bridgelabz.fundoonotes.dto.ImportDtos.View;
import com.bridgelabz.fundoonotes.repository.NoteImportRepository;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NoteImportService {
    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private final NoteImportRepository imports;
    private final NoteWorkbook workbook;
    private final NoteService notes;
    private final Clock clock;

    public NoteImportService(NoteImportRepository imports, NoteWorkbook workbook, NoteService notes, Clock clock) {
        // Store the values needed by the note import service.
        this.imports = imports;
        this.workbook = workbook;
        this.notes = notes;
        this.clock = clock;
    }

    @Transactional
    public View submit(Long owner, MultipartFile file) {
        // Validate the workbook submission before recording an import job.
        String filename = filename(file.getOriginalFilename());
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".xlsx") || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a non-empty .xlsx workbook.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The workbook must be 2 MB or smaller.");
        }
        try {
            long id = imports.create(owner, filename, file.getBytes(), clock.instant());
            return find(owner, id);
        } catch (IOException unreadable) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file could not be read.");
        }
    }

    public View find(Long owner, long id) {
        return imports.find(owner, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found."));
    }

    public List<View> list(Long owner) {
        return imports.latest(owner);
    }

    @Transactional
    public void importNotes(long id) {
        // Process the staged rows and record the outcome for the import.
        imports.lockPending(id).ifPresent(pending -> {
            NoteWorkbook.Rows rows;
            // Scope the input resources to this operation so they are closed afterward.
            try {
                rows = workbook.read(pending.workbook());
            } catch (NoteWorkbook.InvalidWorkbook invalid) {
                imports.finish(id, Status.FAILED, 0, List.of(new RowError(0, invalid.getMessage())), clock.instant());
                return;
            }
            rows.notes().forEach(note -> notes.create(pending.ownerId(), note));
            Status status = rows.notes().isEmpty() ? Status.FAILED : Status.COMPLETED;
            imports.finish(id, status, rows.notes().size(), rows.errors(), clock.instant());
        });
    }

    public void markUnexpectedFailure(long id) {
        // Record an unexpected processing error in the import job's status.
        imports.finish(id, Status.FAILED, 0, List.of(new RowError(0, "Import failed. Try uploading the workbook again.")),
                clock.instant());
    }

    private String filename(String original) {
        // Choose the filename to show with the submitted workbook.
        if (original == null) {
            return "";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).strip();
        if (name.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The filename is too long.");
        }
        return name;
    }
}
