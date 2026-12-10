package study_community_service.dto;

/**
 * Message JSON envoye dans RabbitMQ vers le Notification Service (MS7).
 *
 * Exemple :
 * {
 *   "eventId": "6f1c...", "eventType": "community.session.created",
 *   "producer": "study-community-service", "recipientId": "amine.benali",
 *   "title": "Nouvelle seance de revision", "message": "roua.fatnassi a planifie ...",
 *   "resourceId": 3, "occurredAt": "2026-12-10T20:15:00Z"
 * }
 *
 * eventId : identifiant unique, utilise par MS7 pour ignorer les doublons.
 */
public record NotificationMessage(
        String eventId,
        String eventType,
        String producer,
        String recipientId,
        String title,
        String message,
        Long resourceId,
        String occurredAt
) {
}
