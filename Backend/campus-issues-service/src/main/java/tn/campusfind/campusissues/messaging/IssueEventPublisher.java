package tn.campusfind.campusissues.messaging;

import tn.campusfind.campusissues.config.MessagingProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class IssueEventPublisher {

	public static final String STATUS_CHANGED = "issue.status.changed";
	public static final String COMMENT_ADDED = "issue.comment.added";

	private static final Logger log = LoggerFactory.getLogger(IssueEventPublisher.class);

	private final RabbitTemplate rabbitTemplate;
	private final MessagingProperties messagingProperties;

	public IssueEventPublisher(RabbitTemplate rabbitTemplate, MessagingProperties messagingProperties) {
		this.rabbitTemplate = rabbitTemplate;
		this.messagingProperties = messagingProperties;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onStatusChanged(IssueStatusChangedEvent event) {
		send(STATUS_CHANGED, event.eventId(), event);
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onCommentAdded(IssueCommentAddedEvent event) {
		send(COMMENT_ADDED, event.eventId(), event);
	}

	private void send(String routingKey, String eventId, Object event) {
		try {
			rabbitTemplate.convertAndSend(messagingProperties.exchange(), routingKey, event, message -> {
				message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
				message.getMessageProperties().setMessageId(eventId);
				return message;
			});
			log.info("Published {} eventId={}", routingKey, eventId);
		} catch (RuntimeException ex) {
			log.error("Failed to publish {} eventId={} payload={}", routingKey, eventId, event, ex);
		}
	}
}
