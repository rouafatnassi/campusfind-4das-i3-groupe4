package com.campusfind.workshop.job.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record JobCreateRequest(
        @NotBlank String name,
        @NotBlank String description,
        Boolean available,
        LocalDate date
) {
}
