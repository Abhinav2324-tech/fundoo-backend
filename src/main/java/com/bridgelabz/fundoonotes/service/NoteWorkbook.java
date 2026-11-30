/*
 * Reads the note spreadsheet format and turns worksheet rows into data that
 * the import process can validate.
 */
package com.bridgelabz.fundoonotes.service;

import com.bridgelabz.fundoonotes.dto.ImportDtos.RowError;
import com.bridgelabz.fundoonotes.dto.NoteDtos.Write;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class NoteWorkbook {
    public static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final int MAX_ROWS = 500;
    private static final List<String> HEADERS = List.of("Title", "Content", "Color");
    public record Rows(List<Write> notes, List<RowError> errors) {}

    public static class InvalidWorkbook extends RuntimeException {
        InvalidWorkbook(String message) {
            // Store the values needed by the invalid workbook.
            super(message);
        }
    }

    @PostConstruct
    void setArchiveLimits() {
        // Apply archive limits before reading the spreadsheet data.
        ZipSecureFile.setMaxEntrySize(8L * 1024 * 1024);
        ZipSecureFile.setMaxFileCount(100);
    }

    public byte[] template() throws IOException {
        // Scope the input resources to this operation so they are closed afterward.
        try (var workbook = new XSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Notes");
            Row headers = sheet.createRow(0);
            for (int index = 0; index < HEADERS.size(); index++) {
                headers.createCell(index).setCellValue(HEADERS.get(index));
            }
            sheet.setColumnWidth(0, 30 * 256);
            sheet.setColumnWidth(1, 55 * 256);
            sheet.setColumnWidth(2, 16 * 256);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    public Rows read(byte[] data) {
        // Scope the input resources to this operation so they are closed afterward.
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new InvalidWorkbook("The workbook needs a Notes sheet.");
            }
            var sheet = workbook.getSheetAt(0);
            var formatter = new DataFormatter(java.util.Locale.ROOT);
            checkHeader(sheet.getRow(0), formatter);
            if (sheet.getLastRowNum() > MAX_ROWS) {
                throw new InvalidWorkbook("The workbook can contain up to 500 note rows.");
            }

            List<Write> notes = new ArrayList<>();
            List<RowError> errors = new ArrayList<>();
            for (int index = 1; index <= sheet.getLastRowNum(); index++) {
                Row row = sheet.getRow(index);
                if (row == null) {
                    continue;
                }
                try {
                    Write note = readRow(row, formatter);
                    if (note != null) {
                        notes.add(note);
                    }
                } catch (IllegalArgumentException invalid) {
                    errors.add(new RowError(index + 1, invalid.getMessage()));
                }
            }
            if (notes.isEmpty() && errors.isEmpty()) {
                throw new InvalidWorkbook("Add at least one note row below the headers.");
            }
            return new Rows(notes, errors);
        } catch (InvalidWorkbook invalid) {
            throw invalid;
        } catch (IOException | RuntimeException invalid) {
            throw new InvalidWorkbook("The file could not be read as an Excel workbook.");
        }
    }

    private void checkHeader(Row row, DataFormatter formatter) {
        // Check the worksheet columns before applying the row reader to the data.
        if (row == null
                || !"Title".equalsIgnoreCase(formatter.formatCellValue(row.getCell(0)).strip())
                || !"Content".equalsIgnoreCase(formatter.formatCellValue(row.getCell(1)).strip())) {
            throw new InvalidWorkbook("The first sheet must start with Title and Content column headers.");
        }
        String colorHeader = formatter.formatCellValue(row.getCell(2)).strip();
        // Use the comparison result to select the matching case.
        if (!colorHeader.isEmpty() && !"Color".equalsIgnoreCase(colorHeader)) {
            throw new InvalidWorkbook("The optional third column must be named Color.");
        }
    }

    private Write readRow(Row row, DataFormatter formatter) {
        // Collect the cells used to represent one staged note.
        String title = readCell(row.getCell(0), formatter).strip();
        String content = readCell(row.getCell(1), formatter);
        String color = readCell(row.getCell(2), formatter).strip();
        if (title.isBlank() && content.isBlank()) {
            // Handle the color empty-value check before processing the input.
            if (color.isEmpty()) {
                return null;
            }
            throw new IllegalArgumentException("Add a title or some content.");
        }
        if (title.length() > 200 || content.length() > 20000) {
            throw new IllegalArgumentException("The title or content exceeds the note length limit.");
        }
        if (!color.isEmpty() && !color.matches("#[A-Fa-f0-9]{6}")) {
            throw new IllegalArgumentException("Use a six-digit hex color such as #FFF3CC.");
        }
        return new Write(title, content, color.isEmpty() ? null : color);
    }

    private String readCell(Cell cell, DataFormatter formatter) {
        // Read the worksheet cell in the form expected by the note import.
        if (cell != null && (cell.getCellType() == CellType.FORMULA || cell.getCellType() == CellType.ERROR)) {
            throw new IllegalArgumentException("Use cell values without formulas or errors.");
        }
        return formatter.formatCellValue(cell);
    }
}
