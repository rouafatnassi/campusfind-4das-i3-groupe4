package study_community_service.dto;

/**
 * Corps envoye a MS2 : POST /api/reservations (memes noms que ReservationRequest de Room Reservation).
 * Document de conception MS5 : "Envoyer espaceId, sessionId, groupId, debut, fin et nombre de participants".
 *
 * @param studentId       id User Management de l'organisateur
 * @param reservationDate "2026-12-22"
 * @param startTime       "14:00:00"
 * @param endTime         "16:00:00"
 * @param attendeeCount   nombre de places de la seance
 * @param sessionId       id de la SeanceRevision (MS5)
 * @param groupId         id du GroupeEtude (MS5)
 * @param studySpaceId    id de la salle (espaceId de la seance)
 */
public record ReservationSalleRequest(String studentId, String reservationDate, String startTime, String endTime,
                                      int attendeeCount, String sessionId, String groupId, Long studySpaceId) {
}
