/*
 * Checks spreadsheet template format, valid rows, and malformed workbook handling.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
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

class NoteWorkbookTest {

    private final NoteWorkbook workbook = new NoteWorkbook();

    private byte[] data(String color) {
        // Construct the smallest worksheet that contains a meaningful data row.
        return assertDoesNotThrow(() -> {
            try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
                    var output = new java.io.ByteArrayOutputStream()) {
                var sheet = book.createSheet("Notes");
                var header = sheet.createRow(0);
                header.createCell(0).setCellValue("Title");
                header.createCell(1).setCellValue("Content");
                header.createCell(2).setCellValue("Color");
                var row = sheet.createRow(1);
                row.createCell(0).setCellValue("Roadmap");
                row.createCell(1).setCellValue("Next steps");
                row.createCell(2).setCellValue(color);
                book.write(output);
                return output.toByteArray();
            }
        });
    }

    @Test
    void createsAnExcelFile() {
        // Look for the container signature on the template bytes.
        var bytes = assertDoesNotThrow(workbook::template);
        assertEquals('P', (char) bytes[0]);
        assertEquals('K', (char) bytes[1]);
    }

    @Test
    void rejectsInvalidFileContents() {
        // Plain text is rejected as an unreadable workbook.
        assertThrows(NoteWorkbook.InvalidWorkbook.class, () -> workbook.read("plain text".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsATemplateWithoutNotes() {
        // Require a note row under the template headers.
        var bytes = assertDoesNotThrow(workbook::template);
        assertThrows(NoteWorkbook.InvalidWorkbook.class, () -> workbook.read(bytes));
    }

    @Test
    void readsTitleAndBodyFromAValidRow() {
        // Construct a workbook and read the resulting note fields.
        var result = workbook.read(data("#FFF3CC"));
        assertEquals("Roadmap", result.notes().get(0).title());
        assertEquals("Next steps", result.notes().get(0).content());
    }

    @Test
    void reportsAnInvalidColorInItsRow() {
        // Preserve the worksheet row number in the validation error.
        var result = workbook.read(data("bad-color"));
        assertTrue(result.notes().isEmpty());
        assertEquals(2, result.errors().get(0).row());
    }
}
