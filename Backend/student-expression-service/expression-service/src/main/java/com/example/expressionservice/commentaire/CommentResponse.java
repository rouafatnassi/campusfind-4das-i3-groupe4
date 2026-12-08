package com.example.expressionservice.commentaire;

import java.time.Instant;

public record CommentResponse(
        Long id,
        Long publicationId,
        Integer auteurId,
        Long parentCommentaireId,
        String contenu,
        Instant dateCreation,
        Instant dateModification,
        CommentStatus statut
) {
    public static CommentResponse from(Commentaire commentaire) {
        return new CommentResponse(
                commentaire.getId(),
                commentaire.getPublication().getId(),
                commentaire.getAuteurId(),
                commentaire.getParentCommentaire() == null ? null : commentaire.getParentCommentaire().getId(),
                commentaire.getContenu(),
                commentaire.getDateCreation(),
                commentaire.getDateModification(),
                commentaire.getStatut()
        );
    }
}
