package com.example.expressionservice.reaction;

public class ReactionConflictException extends RuntimeException {

    public ReactionConflictException(Long publicationId, Integer utilisateurId) {
        super("L'utilisateur " + utilisateurId + " a déjà réagi à la publication " + publicationId);
    }
}
