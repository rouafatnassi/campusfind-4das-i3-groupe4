package com.example.expressionservice.signalement;

public class ReportConflictException extends RuntimeException {

    public ReportConflictException(Long id) {
        super("Le signalement " + id + " a déjà été traité");
    }
}
