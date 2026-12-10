package tn.esprit.usermanagement.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ReservationEventListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReservationEventListener.class);

    private final ObjectMapper objectMapper;

    public ReservationEventListener(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = ReservationEventRabbitConfiguration.QUEUE)
    public void receive(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            if (event == null || !event.isObject()) {
                throw new IllegalArgumentException("Reservation event must include eventType and reservationId");
            }
            JsonNode eventType = event.get("eventType");
            JsonNode reservationId = event.get("reservationId");
            if (eventType == null || !eventType.isTextual()
                    || reservationId == null || !reservationId.canConvertToLong()) {
                throw new IllegalArgumentException("Reservation event must include eventType and reservationId");
            }
            LOGGER.info("Received Room Reservation event: type={}, reservationId={}",
                    eventType.asText(), reservationId.asLong());
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not parse Room Reservation event", exception);
        }
    }
}
