
package lostfoundservice.producer;

import lostfoundservice.config.RabbitMQConfig;
import lostfoundservice.entity.Annonce;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class AnnonceProducer {

    private final RabbitTemplate rabbitTemplate;

    public AnnonceProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publierAnnonce(Annonce annonce, List<String> recipientIds) {

        String eventType = annonce.getType().name().equals("PERDU")
                ? "AnnoncePerdueCreee"
                : "AnnonceTrouveeCreee";

        String routingKey = annonce.getType().name().equals("PERDU")
                ? RabbitMQConfig.CLE_ANNONCE_PERDUE
                : RabbitMQConfig.CLE_ANNONCE_TROUVEE;

        Map<String, Object> payload = Map.of(
                "titre", annonce.getTitre(),
                "contenu", "Nouvelle annonce : " + annonce.getTitre(),
                "ressourceType", "ANNONCE",
                "ressourceId", String.valueOf(annonce.getIdAnnonce())
        );

        Map<String, Object> evenement = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "sourceService", "lost-found-service",
                "eventType", eventType,
                "occurredAt", Instant.now().toString(),
                "recipientIds", recipientIds,
                "payload", payload
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                routingKey,
                evenement
        );
    }
}
