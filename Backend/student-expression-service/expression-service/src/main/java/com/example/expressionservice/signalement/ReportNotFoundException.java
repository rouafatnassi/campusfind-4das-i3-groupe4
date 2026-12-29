package com.example.expressionservice.signalement;

public class ReportNotFoundException extends RuntimeException {

    public ReportNotFoundException(Long id) {
        super("Signalement " + id + " introuvable");
    }
}
