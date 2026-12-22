package study_community_service.dto;

public record VerificationSeanceResponse(
        String etudiantId,
        String nomEtudiant,
        Long salleId,
        Boolean salleDisponible,
        String message
) {
}
