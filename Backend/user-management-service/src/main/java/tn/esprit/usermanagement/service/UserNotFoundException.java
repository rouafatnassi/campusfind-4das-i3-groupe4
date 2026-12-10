package tn.esprit.usermanagement.service;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(Long id) {
        super("Utilisateur " + id + " introuvable");
    }

    public UserNotFoundException(String email) {
        super("Utilisateur avec l'email " + email + " introuvable");
    }
}
