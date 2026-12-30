package com.example.expressionservice.notification;

import com.example.expressionservice.commentaire.Commentaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationEventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;
    private final String exchange;
    private final String routingKey;

    public NotificationEventPublisher(
            RabbitTemplate rabbitTemplate,
            JsonMapper jsonMapper,
            @Value("${notification.rabbit.exchange}") String exchange,
            @Value("${notification.rabbit.routing-key}") String routingKey
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    public void publishPostCommented(Commentaire comment) {
        NotificationEvent event = new NotificationEvent(
                UUID.randomUUID().toString(),
                "expression-service",
                "PostCommented",
                Instant.now(),
                List.of(String.valueOf(comment.getPublication().getAuteurId())),
                new NotificationEvent.PostCommentedPayload(
                        comment.getPublication().getId(),
                        comment.getId(),
                        comment.getAuteurId()
                )
        );

        MessageProperties properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(event.eventId());
        byte[] body = jsonMapper.writeValueAsString(event).getBytes(StandardCharsets.UTF_8);
        try {
            rabbitTemplate.send(exchange, routingKey, new Message(body, properties));
        } catch (AmqpException exception) {
            // Le commentaire est enregistre meme si RabbitMQ est indisponible
            LOG.warn("Notification {} non envoyee : {}", event.eventId(), exception.getMessage());
        }
    }
}
