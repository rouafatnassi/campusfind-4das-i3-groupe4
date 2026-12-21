package study_community_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * DTO distant : reponse de MS1 User Management, GET /api/users/{id}.
 * Seuls les champs utiles a Study Community sont repris (les autres sont ignores).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UtilisateurDto(Long id, String firstName, String lastName, String pseudo, String email) {

    /** "Roua Fatnassi" (ou le pseudo, ou "Etudiant n°1" si le nom est vide). */
    public String nomComplet() {
        String nom = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        if (!nom.isEmpty()) {
            return nom;
        }
        return pseudo != null && !pseudo.isBlank() ? pseudo : "Étudiant n°" + id;
    }
}
