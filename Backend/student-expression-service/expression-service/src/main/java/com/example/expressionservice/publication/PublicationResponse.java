package com.example.expressionservice.publication;

import java.time.Instant;

public record PublicationResponse(
        Long id,
        Integer auteurId,
        String contenu,
        boolean estAnonyme,
        PublicationCategory categorie,
        Instant dateCreation,
        Instant dateModification,
        String statut
) {
    public static PublicationResponse from(Publication publication) {
        return new PublicationResponse(
                publication.getId(),
                publication.isEstAnonyme() ? null : publication.getAuteurId(),
                publication.getContenu(),
                publication.isEstAnonyme(),
                publication.getCategorie(),
                publication.getDateCreation(),
                publication.getDateModification(),
                publication.getStatut()
        );
    }
}
