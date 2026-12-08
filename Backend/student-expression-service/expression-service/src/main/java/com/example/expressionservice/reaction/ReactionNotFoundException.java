package com.example.expressionservice.reaction;

public class ReactionNotFoundException extends RuntimeException {

    public ReactionNotFoundException(Long publicationId, Integer utilisateurId) {
        super("Réaction introuvable pour l'utilisateur " + utilisateurId
                + " sur la publication " + publicationId);
    }
}
