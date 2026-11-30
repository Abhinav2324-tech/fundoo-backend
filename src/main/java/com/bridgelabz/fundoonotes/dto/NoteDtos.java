/*
 * Defines the API payloads for reading, creating, and updating notes and
 * their metadata.
 */
package com.bridgelabz.fundoonotes.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class NoteDtos {
    private NoteDtos() {
    }

    // The record components define the values carried together by this type.
    public record Write(
            @Size(max = 200) String title,
            @Size(max = 20000) String content,
            @Pattern(regexp = "#[A-Fa-f0-9]{6}") String color) {}

    public enum Status { ACTIVE, ARCHIVED, TRASHED }
    public enum Action { PIN, UNPIN, ARCHIVE, UNARCHIVE, TRASH, RESTORE }

    public record StateChange(@jakarta.validation.constraints.NotNull Action action) {}

    public record Reminder(@jakarta.validation.constraints.NotNull Instant at) {}

    public record View(Long id, String title, String content, String color,
                       boolean pinned, boolean archived, boolean trashed,
                       Instant createdAt, Instant updatedAt, List<LabelDtos.View> labels,
                       Instant reminderAt, Instant reminderSentAt) {}
}
