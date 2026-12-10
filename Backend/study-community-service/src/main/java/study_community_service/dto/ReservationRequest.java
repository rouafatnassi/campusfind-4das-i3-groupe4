package study_community_service.dto;

/** Corps envoye a MS2 : POST /api/reservations. */
public record ReservationRequest(Long salleId, String debut, String fin, String etudiantId, String motif) {
}
