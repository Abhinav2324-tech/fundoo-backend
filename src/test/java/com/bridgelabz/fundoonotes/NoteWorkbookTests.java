/*
 * Exercises note workbook behavior and checks the expected results for the
 * cases in this use case.
 */
package com.bridgelabz.fundoonotes;

import static org.junit.jupiter.api.Assertions.*;

import com.bridgelabz.fundoonotes.service.NoteWorkbook;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class NoteWorkbookTests {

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
