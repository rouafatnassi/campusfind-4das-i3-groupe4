package study_community_service.dto;

/**
 * Profil simplifie d'un etudiant renvoye au frontend (onglet Membres > Profil).
 * Construit a partir de la reponse de MS1 (UtilisateurDto).
 */
public record EtudiantDto(String id, String nom) {

    public static EtudiantDto depuis(UtilisateurDto u) {
        return new EtudiantDto(String.valueOf(u.id()), u.nomComplet());
    }
}
