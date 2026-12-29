package tn.campusfind.campusissues.messaging;

import tn.campusfind.campusissues.config.MessagingProperties;
import tn.campusfind.campusissues.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
public class IssueEventPublisher {

	public static final String SOURCE_SERVICE = "campus-issues";
	public static final String STATUS_CHANGED_EVENT = "IssueStatusChanged";
	public static final String COMMENT_ADDED_EVENT = "IssueCommentAdded";
	public static final String STATUS_CHANGED_ROUTING_KEY = "issues.status.changed";
	public static final String COMMENT_ADDED_ROUTING_KEY = "issues.comment.added";

	private static final Logger log = LoggerFactory.getLogger(IssueEventPublisher.class);

	private final RabbitTemplate rabbitTemplate;
	private final MessagingProperties messagingProperties;

	public IssueEventPublisher(RabbitTemplate rabbitTemplate, MessagingProperties messagingProperties) {
		this.rabbitTemplate = rabbitTemplate;
		this.messagingProperties = messagingProperties;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onStatusChanged(IssueStatusChangedEvent event) {
		String statusLabel = statusLabelFr(event.newStatus());
		String priority = ("RESOLVED".equals(event.newStatus()) || "REJECTED".equals(event.newStatus()))
				? "IMPORTANTE"
				: "NORMALE";
		String noteSuffix = (event.note() != null && !event.note().isBlank())
				? " Note : " + event.note().trim()
				: "";

		IssueNotificationEvent payload = new IssueNotificationEvent(
				event.eventId(),
				SOURCE_SERVICE,
				STATUS_CHANGED_EVENT,
				event.occurredAt(),
				List.of(String.valueOf(event.userId())),
				new IssueNotificationEvent.Payload(
						"issue.status.changed",
						"Signalement " + statusLabel,
						"Votre signalement « " + event.title() + " » est passé au statut " + statusLabel + "." + noteSuffix,
						priority,
						"SIGNALEMENT",
						String.valueOf(event.issueId())
				)
		);
		send(STATUS_CHANGED_ROUTING_KEY, event.eventId(), payload);
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onCommentAdded(IssueCommentAddedEvent event) {
		String excerpt = event.content() == null ? "" : event.content().trim();
		if (excerpt.length() > 160) {
			excerpt = excerpt.substring(0, 157) + "...";
		}

		IssueNotificationEvent payload = new IssueNotificationEvent(
				event.eventId(),
				SOURCE_SERVICE,
				COMMENT_ADDED_EVENT,
				event.occurredAt(),
				List.of(String.valueOf(event.issueOwnerId())),
				new IssueNotificationEvent.Payload(
						"issue.comment.added",
						"Nouveau commentaire sur votre signalement",
						"Un commentaire a été ajouté sur « " + event.issueTitle() + " » : " + excerpt,
						"NORMALE",
						"SIGNALEMENT",
						String.valueOf(event.issueId())
				)
		);
		send(COMMENT_ADDED_ROUTING_KEY, event.eventId(), payload);
	}

	private void send(String routingKey, String eventId, IssueNotificationEvent event) {
		String exchange = (messagingProperties.exchange() == null || messagingProperties.exchange().isBlank())
				? RabbitConfig.DEFAULT_EXCHANGE
				: messagingProperties.exchange();
		try {
			rabbitTemplate.convertAndSend(exchange, routingKey, event, message -> {
				message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
				message.getMessageProperties().setMessageId(eventId);
				return message;
			});
			log.info("Published {} ({}) eventId={} to {}", event.eventType(), routingKey, eventId, exchange);
		} catch (RuntimeException ex) {
			log.error("Failed to publish {} eventId={} (database transaction already committed)", routingKey, eventId, ex);
		}
	}

	private String statusLabelFr(String status) {
		if (status == null) {
			return "mis à jour";
		}
		return switch (status) {
			case "IN_PROGRESS" -> "en cours";
			case "RESOLVED" -> "résolu";
			case "REJECTED" -> "rejeté";
			case "SUBMITTED" -> "soumis";
			default -> status.toLowerCase();
		};
	}
}
