package com.example.expressionservice.reaction;

import java.time.Instant;

public record ReactionResponse(
        Long id,
        Long publicationId,
        Integer utilisateurId,
        ReactionType type,
        Instant dateCreation
) {
    public static ReactionResponse from(Reaction reaction) {
        return new ReactionResponse(
                reaction.getId(),
                reaction.getPublicationId(),
                reaction.getUtilisateurId(),
                reaction.getType(),
                reaction.getDateCreation()
        );
    }
}
