package tn.campusfind.campusissues.messaging;

import tn.campusfind.campusissues.config.MessagingProperties;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class IssueEventPublisherTest {

	@Test
	void publishesStatusChangeOnTheTopicExchange() {
		RabbitTemplate template = mock(RabbitTemplate.class);
		IssueEventPublisher publisher = new IssueEventPublisher(template, new MessagingProperties("freespace.events"));
		IssueStatusChangedEvent event = new IssueStatusChangedEvent(
				"evt-1", "2026-01-01T00:00:00Z", IssueEventPublisher.STATUS_CHANGED,
				5L, 1L, 2L, "Lamp", "SUBMITTED", "IN_PROGRESS", 9L, "On it");

		publisher.onStatusChanged(event);

		verify(template).convertAndSend(
				eq("freespace.events"),
				eq("issue.status.changed"),
				eq(event),
				any(MessagePostProcessor.class));
	}

	@Test
	void publishesCommentAddedOnTheTopicExchange() {
		RabbitTemplate template = mock(RabbitTemplate.class);
		IssueEventPublisher publisher = new IssueEventPublisher(template, new MessagingProperties("freespace.events"));
		IssueCommentAddedEvent event = new IssueCommentAddedEvent(
				"evt-2", "2026-01-01T00:00:00Z", IssueEventPublisher.COMMENT_ADDED,
				5L, 11L, 9L, 1L, "Lamp", "Investigating");

		publisher.onCommentAdded(event);

		verify(template).convertAndSend(
				eq("freespace.events"),
				eq("issue.comment.added"),
				eq(event),
				any(MessagePostProcessor.class));
	}
}
