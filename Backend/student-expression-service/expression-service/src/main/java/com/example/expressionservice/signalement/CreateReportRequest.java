package com.example.expressionservice.signalement;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateReportRequest(
        @NotNull @Positive Integer auteurId,
        @Positive Long publicationId,
        @Positive Long commentaireId,
        @NotBlank @Size(max = 255) String motif
) {
}
