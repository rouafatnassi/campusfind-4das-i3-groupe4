package com.campusfind.roomreservationservice.security;

/**
 * Levée quand le token Keycloak (client_credentials) ne peut pas être obtenu.
 */
public class KeycloakUnavailableException extends RuntimeException {
    public KeycloakUnavailableException(String message) {
        super(message);
    }

    public KeycloakUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
