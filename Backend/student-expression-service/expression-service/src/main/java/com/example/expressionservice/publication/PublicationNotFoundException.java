package com.example.expressionservice.publication;

public class PublicationNotFoundException extends RuntimeException {

    public PublicationNotFoundException(Long id) {
        super("Publication " + id + " introuvable");
    }
}
