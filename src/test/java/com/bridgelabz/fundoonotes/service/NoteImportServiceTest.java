/*
 * Checks validation, persistence delegation, and processing of queued import jobs.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.ImportDtos.*;
import com.bridgelabz.fundoonotes.repository.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NoteImportServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final NoteImportRepository imports = mock(NoteImportRepository.class);

    private final NoteImportService service = new NoteImportService(imports, mock(NoteWorkbook.class), mock(NoteService.class), Clock.fixed(NOW, ZoneOffset.UTC));

    private static MockMultipartFile file(String name, int size) {
        // Produce an upload with a controlled filename and size.
        return new MockMultipartFile("file", name, NoteWorkbook.CONTENT_TYPE, new byte[size]);
    }

    @Test
    void rejectsAFileWithAnUnsupportedExtension() {
        // Validate the workbook name before creating database work.
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.submit(7L, file("notes.txt", 1))).getStatusCode().value());
        verifyNoInteractions(imports);
    }

    @Test
    void rejectsAnEmptyWorkbook() {
        // A correctly named file still needs some contents.
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> service.submit(7L, file("notes.xlsx", 0))).getStatusCode().value());
    }

    @Test
    void rejectsOversizedInput() {
        // Apply the upload size limit before submitting an import job.
        assertEquals(413, assertThrows(ResponseStatusException.class, () -> service.submit(7L, file("notes.xlsx", 2 * 1024 * 1024 + 1))).getStatusCode().value());
    }

    @Test
    void submitsAnImportAndReturnsItsJobRecord() {
        // Persist the workbook using the supplied clock and return its view.
        var expected = new View(8L, "notes.xlsx", Status.PENDING, 0, List.of(), NOW, null);
        when(imports.create(eq(7L), eq("notes.xlsx"), any(byte[].class), eq(NOW))).thenReturn(8L);
        when(imports.find(7L, 8L)).thenReturn(Optional.of(expected));
        assertSame(expected, service.submit(7L, file("notes.xlsx", 3)));
    }

    @Test
    void reportsUnknownJobs() {
        // Translate the missing owner-qualified lookup into HTTP 404.
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.find(7L, 8L)).getStatusCode().value());
    }
}
