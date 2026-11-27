package com.bridgelabz.fundoonotes.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class NoteDtos {
    private NoteDtos() {
    }

    public record Write(
            @Size(max = 200) String title,
            @Size(max = 20000) String content,
            @Pattern(regexp = "#[A-Fa-f0-9]{6}") String color) {}

    public record View(Long id, String title, String content, String color,
                       boolean pinned, boolean archived, boolean trashed,
                       Instant createdAt, Instant updatedAt) {}
}
