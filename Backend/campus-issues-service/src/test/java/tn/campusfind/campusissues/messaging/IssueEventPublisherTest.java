package tn.campusfind.campusissues.messaging;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.campusfind.campusissues.config.MessagingProperties;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class IssueEventPublisherTest {

	@Test
	void publishesStatusChangeMatchingMs7Contract() {
		RabbitTemplate template = mock(RabbitTemplate.class);
		IssueEventPublisher publisher = new IssueEventPublisher(template, new MessagingProperties("issues.events"));
		IssueStatusChangedEvent event = new IssueStatusChangedEvent(
				"evt-1", "2026-01-01T00:00:00Z", IssueEventPublisher.STATUS_CHANGED_EVENT,
				5L, 1L, 2L, "Lamp", "SUBMITTED", "IN_PROGRESS", 9L, "On it");

		publisher.onStatusChanged(event);

		ArgumentCaptor<IssueNotificationEvent> captor = ArgumentCaptor.forClass(IssueNotificationEvent.class);
		verify(template).convertAndSend(
				eq("issues.events"),
				eq("issues.status.changed"),
				captor.capture(),
				any(MessagePostProcessor.class));

		IssueNotificationEvent sent = captor.getValue();
		assertEquals("evt-1", sent.eventId());
		assertEquals("campus-issues", sent.sourceService());
		assertEquals("IssueStatusChanged", sent.eventType());
		assertEquals(List.of("1"), sent.recipientIds());
		assertEquals("NORMALE", sent.payload().priorite());
		assertEquals("SIGNALEMENT", sent.payload().ressourceType());
		assertEquals("5", sent.payload().ressourceId());
		assertTrue(sent.payload().contenu().contains("On it"));
	}

	@Test
	void publishesCommentAddedMatchingMs7Contract() {
		RabbitTemplate template = mock(RabbitTemplate.class);
		IssueEventPublisher publisher = new IssueEventPublisher(template, new MessagingProperties("issues.events"));
		IssueCommentAddedEvent event = new IssueCommentAddedEvent(
				"evt-2", "2026-01-01T00:00:00Z", IssueEventPublisher.COMMENT_ADDED_EVENT,
				5L, 11L, 2L, 1L, "Lamp", "Investigating");

		publisher.onCommentAdded(event);

		ArgumentCaptor<IssueNotificationEvent> captor = ArgumentCaptor.forClass(IssueNotificationEvent.class);
		verify(template).convertAndSend(
				eq("issues.events"),
				eq("issues.comment.added"),
				captor.capture(),
				any(MessagePostProcessor.class));

		IssueNotificationEvent sent = captor.getValue();
		assertEquals("evt-2", sent.eventId());
		assertEquals("campus-issues", sent.sourceService());
		assertEquals("IssueCommentAdded", sent.eventType());
		assertEquals(List.of("1"), sent.recipientIds());
		assertEquals("SIGNALEMENT", sent.payload().ressourceType());
		assertEquals("5", sent.payload().ressourceId());
		assertTrue(sent.payload().contenu().contains("Investigating"));
	}

	@Test
	void rabbitFailureDoesNotThrow() {
		RabbitTemplate template = mock(RabbitTemplate.class);
		doThrow(new RuntimeException("RabbitMQ down"))
				.when(template)
				.convertAndSend(any(String.class), any(String.class), any(Object.class), any(MessagePostProcessor.class));

		IssueEventPublisher publisher = new IssueEventPublisher(template, new MessagingProperties("issues.events"));
		IssueStatusChangedEvent event = new IssueStatusChangedEvent(
				"evt-3", "2026-01-01T00:00:00Z", IssueEventPublisher.STATUS_CHANGED_EVENT,
				5L, 1L, 2L, "Lamp", "SUBMITTED", "RESOLVED", 2L, "Fixed");

		assertDoesNotThrow(() -> publisher.onStatusChanged(event));
	}
}
