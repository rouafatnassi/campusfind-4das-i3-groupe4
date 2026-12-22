package com.campusfind.roomreservationservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Vue partielle de l'utilisateur renvoyé par user-management-service (GET /api/users/{id}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String role,
        String status
) {
}
