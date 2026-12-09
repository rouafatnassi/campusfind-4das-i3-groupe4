package study_community_service.integration;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import java.time.Instant;
import java.util.Map;

@Component
public class CommunityEvents {
    private final ObjectProvider<RabbitTemplate> rabbit;
    private final boolean enabled;
    public CommunityEvents(ObjectProvider<RabbitTemplate> rabbit,
            @Value("${community.notifications.enabled:false}") boolean enabled) {
        this.rabbit = rabbit;
        this.enabled = enabled;
    }

    /** Contrat provisoire à valider avec l'équipe du Notification Service (S7). */
    public void publish(String type, String recipient, Long resourceId) {
        if (!enabled) return;
        rabbit.getObject().convertAndSend("campusfind.notification.events", "community." + type,
                Map.of("eventType", "community." + type, "recipientId", recipient,
                        "resourceId", resourceId, "occurredAt", Instant.now().toString()));
    }
}

@Configuration
class EventExchangeConfig {
    @Bean
    @ConditionalOnProperty(name = "community.notifications.enabled", havingValue = "true")
    TopicExchange communityExchange() {
        return new TopicExchange("campusfind.notification.events", true, false);
    }
}
