package com.example.expressionservice.publication;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.web.multipart.MultipartFile;

public record CreatePublicationRequest(
        @NotNull @Positive Integer auteurId,
        @NotBlank String contenu,
        @NotNull Boolean estAnonyme,
        @NotNull PublicationCategory categorie,
        MultipartFile image
) {
}
