/*
 * Accepts note import requests and exposes the status of submitted import
 * jobs.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.dto.ImportDtos.View;
import com.bridgelabz.fundoonotes.service.NoteImportService;
import com.bridgelabz.fundoonotes.service.NoteWorkbook;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/imports")
public class NoteImportController {
    private final NoteImportService imports;
    private final NoteWorkbook workbook;

    public NoteImportController(NoteImportService imports, NoteWorkbook workbook) {
        // Store the values needed by the note import controller.
        this.imports = imports;
        this.workbook = workbook;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public View upload(@AuthenticationPrincipal Long owner, @RequestParam("file") MultipartFile file) {
        return imports.submit(owner, file);
    }

    @GetMapping
    public List<View> recent(@AuthenticationPrincipal Long owner) {
        return imports.list(owner);
    }

    @GetMapping("/{id}")
    public View status(@AuthenticationPrincipal Long owner, @PathVariable long id) {
        return imports.find(owner, id);
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template() throws IOException {
        // Return the workbook template as a downloadable HTTP response.
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(NoteWorkbook.CONTENT_TYPE))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"fundoo-notes-template.xlsx\"")
                .body(workbook.template());
    }
}
