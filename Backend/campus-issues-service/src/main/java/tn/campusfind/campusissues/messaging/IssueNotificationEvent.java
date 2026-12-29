package tn.campusfind.campusissues.messaging;

import java.util.List;

/**
 * Event contract consumed by Notification Service (MS7).
 * Matches notification-messaging-service/src/domain/evenement.js.
 */
public record IssueNotificationEvent(
		String eventId,
		String sourceService,
		String eventType,
		String occurredAt,
		List<String> recipientIds,
		Payload payload
) {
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
