package study_community_service.dto;

/** DTO distant : reponse de GET /api/reservations/availability (MS2). */
public record DisponibiliteSalleDto(Long salleId, Boolean disponible) {
}
