package tn.campusfind.campusissues.messaging;

public record IssueCommentAddedEvent(
		String eventId,
		String occurredAt,
		String eventType,
		Long issueId,
		Long commentId,
		Long authorId,
		Long issueOwnerId,
		String issueTitle,
		String content
) {
}
