package com.bridgelabz.fundoonotes.dto;

import java.time.Instant;
import java.util.List;

public final class ImportDtos {
    private ImportDtos() {
    }

    public enum Status { PENDING, COMPLETED, FAILED }

    public record RowError(int row, String message) {}

    public record View(long id, String filename, Status status, int importedCount,
                       List<RowError> errors, Instant createdAt, Instant completedAt) {}
}
