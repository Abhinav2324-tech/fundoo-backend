/*
 * Checks spreadsheet template format, valid rows, and malformed workbook handling.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.service.NoteWorkbook;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.*;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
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

    @Nested
    class ExistingNoteWorkbookTests {

        private final NoteWorkbook workbook = new NoteWorkbook();

        private byte[] sheet(String titleHeader, String color) throws Exception {
            // Exercise sheet and check the expected outcome.
            try (var book = new XSSFWorkbook(); var bytes = new ByteArrayOutputStream()) {
                var notes = book.createSheet("Notes");
                var header = notes.createRow(0);
                header.createCell(0).setCellValue(titleHeader);
                header.createCell(1).setCellValue("Content");
                header.createCell(2).setCellValue("Color");
                var row = notes.createRow(1);
                row.createCell(0).setCellValue(" Shopping ");
                row.createCell(1).setCellValue("Milk");
                row.createCell(2).setCellValue(color);
                book.write(bytes);
                return bytes.toByteArray();
            }
        }

        @Test
        void exportsTheSpreadsheetHeaders() throws Exception {
            // Exercise exports the spreadsheet headers and check the expected outcome.
            try (var book = new XSSFWorkbook(new ByteArrayInputStream(workbook.template()))) {
                var header = book.getSheet("Notes").getRow(0);
                assertEquals("Title", header.getCell(0).getStringCellValue());
                assertEquals("Content", header.getCell(1).getStringCellValue());
                assertEquals("Color", header.getCell(2).getStringCellValue());
            }
        }

        @Test
        void readsANoteWithItsColor() throws Exception {
            // Exercise reads a note with its color and check the expected outcome.
            var parsed = workbook.read(sheet("Title", " #AABBCC "));
            assertTrue(parsed.errors().isEmpty());
            assertEquals("Shopping", parsed.notes().get(0).title());
            assertEquals("#AABBCC", parsed.notes().get(0).color());
        }

        @Test
        void allowsTheColorToBeUnspecified() throws Exception {
            // Exercise allows the color to be unspecified and check the expected outcome.
            assertNull(workbook.read(sheet("Title", "")).notes().get(0).color());
        }

        @Test
        void reportsInvalidColorOnTheCorrectRow() throws Exception {
            // Exercise reports invalid color on the correct row and check the expected outcome.
            var parsed = workbook.read(sheet("Title", "blue"));
            assertTrue(parsed.notes().isEmpty());
            assertEquals(2, parsed.errors().get(0).row());
        }

        @Test
        void rejectsAnUnexpectedHeader() throws Exception {
            // Check that the code rejects an unexpected header.
            assertThrows(NoteWorkbook.InvalidWorkbook.class, () -> workbook.read(sheet("Wrong", "")));
        }
    }
}
