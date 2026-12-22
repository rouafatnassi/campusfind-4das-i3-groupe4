package tn.campusfind.campusissues.messaging;

public record IssueStatusChangedEvent(
		String eventId,
		String occurredAt,
		String eventType,
		Long issueId,
		Long userId,
		Long spaceId,
		String title,
		String oldStatus,
		String newStatus,
		Long changedBy,
		String note
) {
}
