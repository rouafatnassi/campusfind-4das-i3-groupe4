package study_community_service.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ (atelier RabbitMQ, partie C).
 *
 * @Configuration : classe de configuration detectee par Spring.
 * @Bean          : l'objet retourne est un bean gere par Spring.
 */
@Configuration
public class RabbitMQConfig {

    /** Nom de la file lue par le Notification Service (MS7), cf. ArchitectureGlobale. */
    public static final String NOTIFICATION_QUEUE = "notifications.queue";

    /**
     * Declare une queue DURABLE (sa definition survit au redemarrage du broker).
     * Comme dans le TP, la queue est declaree des le demarrage : ainsi un message
     * envoye avant le demarrage du consommateur Node.js n'est pas perdu.
     */
    @Bean
    public Queue notificationQueue() {
        return new Queue(NOTIFICATION_QUEUE, true);
    }

    /**
     * Difference avec le TP : le TP envoie un simple texte (String).
     * Ici le consommateur est en Node.js et doit enregistrer les champs dans MongoDB,
     * on envoie donc un objet converti en JSON. Spring Boot branche automatiquement
     * ce convertisseur sur le RabbitTemplate.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
