package study_community_service.dto;

/** Reponse de MS2 : id de la reservation et statut "CONFIRMED" ou "REJECTED". */
public record ReservationResponse(Long id, String statut) {
}
