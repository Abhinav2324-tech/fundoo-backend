/*
 * Checks the response records that carry workbook jobs and row-level errors.
 */
package com.bridgelabz.fundoonotes.dto;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.ImportDtos.*;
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

class ImportDtosTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void retainsTheUploadedFilename() {
        // Keep the public filename with the import job.
        assertEquals("notes.xlsx", new View(8L, "notes.xlsx", Status.PENDING, 0, List.of(), NOW, null).filename());
    }

    @Test
    void retainsAPendingStateWithoutACompletionTime() {
        // Pending work has a creation time but no completed date.
        var pending = new View(8L, "notes.xlsx", Status.PENDING, 0, List.of(), NOW, null);
        assertEquals(Status.PENDING, pending.status());
        assertEquals(NOW, pending.createdAt());
        assertNull(pending.completedAt());
    }

    @Test
    void exposesCompletedNoteCount() {
        // Return the count produced by a completed import.
        var result = new View(8L, "notes.xlsx", Status.COMPLETED, 3, List.of(), NOW, NOW.plusSeconds(10));
        assertEquals(3, result.importedCount());
    }

    @Test
    void retainsTheFailedRowNumber() {
        // Use worksheet row numbers when displaying import errors.
        var error = new RowError(2, "Invalid color");
        assertEquals(2, error.row());
        assertEquals("Invalid color", error.message());
    }

    @Test
    void returnsErrorsAlongsideAJobFailure() {
        // The API preserves row diagnostics with failed job status.
        var errors = List.of(new RowError(2, "Invalid color"));
        var result = new View(8L, "notes.xlsx", Status.FAILED, 0, errors, NOW, NOW);
        assertEquals(errors, result.errors());
    }
}
