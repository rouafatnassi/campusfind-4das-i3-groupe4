package com.example.expressionservice.publication;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

public record UpdatePublicationRequest(
        @NotBlank String contenu,
        @NotNull Boolean estAnonyme,
        @NotNull PublicationCategory categorie,
        MultipartFile image,
        Boolean supprimerImage
) {
}
