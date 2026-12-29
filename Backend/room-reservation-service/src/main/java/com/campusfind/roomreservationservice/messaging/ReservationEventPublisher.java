package com.campusfind.roomreservationservice.messaging;

import com.campusfind.roomreservationservice.dto.response.ReservationResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class ReservationEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(ReservationEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public ReservationEventPublisher(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishConfirmed(ReservationResponse reservation) {
        publish("reservation.confirmed", reservation);
    }

    public void publishCancelled(ReservationResponse reservation) {
        publish("reservation.cancelled", reservation);
    }

    private void publish(String eventType, ReservationResponse reservation) {
        ReservationEvent event = new ReservationEvent(
                UUID.randomUUID().toString(),
                eventType,
                LocalDateTime.now(),
                reservation.id(),
                reservation.studentId(),
                reservation.reservationDate(),
                reservation.startTime(),
                reservation.endTime(),
                reservation.studySpaceId(),
                reservation.sessionId(),
                reservation.groupId()
        );
        try {
            String payload = objectMapper.writeValueAsString(event);
            rabbitTemplate.convertAndSend(
                    ReservationRabbitConfiguration.EXCHANGE,
                    eventType,
                    payload,
                    message -> {
                        message.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
                        message.getMessageProperties().setMessageId(event.eventId());
                        return message;
                    }
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize reservation event", exception);
        } catch (AmqpException exception) {
            // RabbitMQ indisponible : la réservation reste valide, seule la notification n'est pas envoyée.
            log.warn("RabbitMQ indisponible : événement {} non envoyé pour la réservation {}",
                    eventType, reservation.id(), exception);
        }
    }
}
