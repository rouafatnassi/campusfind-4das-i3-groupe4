package com.example.expressionservice.publication;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdatePublicationRequest(
        @NotBlank String contenu,
        @NotNull Boolean estAnonyme,
        @NotNull PublicationCategory categorie
) {
}
