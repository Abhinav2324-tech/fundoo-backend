package com.bridgelabz.fundoonotes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;

public final class LabelDtos {
    private LabelDtos() {
    }

    public record Write(@NotBlank @Size(max = 60) String name) {}

    public record View(Long id, String name) {}

    public record Assignment(@NotNull @Size(max = 30) Set<@NotNull @Positive Long> labelIds) {}
}
