package com.example.expressionservice.commentaire;

public class CommentNotFoundException extends RuntimeException {

    public CommentNotFoundException(Long id) {
        super("Commentaire " + id + " introuvable");
    }
}
