package com.example.expressionservice.commentaire;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateCommentRequest(
        @NotNull @Positive Integer auteurId,
        @NotBlank String contenu,
        @Positive Long parentCommentaireId
) {
}
