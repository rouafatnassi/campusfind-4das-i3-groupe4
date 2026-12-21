package study_community_service.dto;

import java.util.List;

/**
 * Evenement publie dans RabbitMQ pour le Notification Service (MS7).
 * Respecte le "contrat minimal d'un evenement" du document de conception MS7 :
 *
 * {
 *   "eventId": "6f1c...",                       identifiant unique (MS7 ignore les doublons)
 *   "sourceService": "study-community-service",
 *   "eventType": "NewGroupActivity",            ou "GroupSessionCancelled"
 *   "occurredAt": "2026-12-21T14:00:00Z",
 *   "recipientIds": ["2", "3"],                  ids User Management des destinataires
 *   "payload": { "action": "session.created", "titre": "...", "contenu": "...",
 *                "priorite": "NORMALE", "ressourceType": "GROUPE", "ressourceId": "4" }
 * }
 */
public record CommunityEvent(
        String eventId,
        String sourceService,
        String eventType,
        String occurredAt,
        List<String> recipientIds,
        Payload payload
) {
    /** Donnees utiles a l'affichage de la notification (sans secret). */
    public record Payload(
            String action,
            String titre,
            String contenu,
            String priorite,
            String ressourceType,
            String ressourceId
    ) {
    }
}
