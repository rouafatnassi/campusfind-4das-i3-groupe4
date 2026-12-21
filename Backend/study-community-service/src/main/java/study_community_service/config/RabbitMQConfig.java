package study_community_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ (atelier RabbitMQ, partie C).
 *
 * Document de conception Study Community, section 2.3 :
 * Study Community publie NewGroupActivity dans l'exchange "community.events"
 * (cle "community.activity.new") ; la file "notifications.queue" est lue par MS7.
 *
 *   Study Community --(community.activity.new)--> [community.events] --(community.#)--> notifications.queue --> MS7
 *
 * Room Reservation fait la meme chose avec son exchange "reservation.events".
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "community.events";
    public static final String NOTIFICATION_QUEUE = "notifications.queue";
    public static final String CLE_ACTIVITE = "community.activity.new";
    public static final String CLE_SEANCE_ANNULEE = "community.session.cancelled";

    /** Exchange de type topic : il route selon la cle du message. */
    @Bean
    public TopicExchange communityExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /**
     * Queue DURABLE (meme declaration que Room Reservation et le Notification Service).
     * Elle est declaree des le demarrage : un message envoye avant le demarrage de MS7 n'est pas perdu.
     */
    @Bean
    public Queue notificationQueue() {
        return new Queue(NOTIFICATION_QUEUE, true);
    }

    /** Tous les evenements "community.*" arrivent dans notifications.queue. */
    @Bean
    public Binding notificationBinding(Queue notificationQueue, TopicExchange communityExchange) {
        return BindingBuilder.bind(notificationQueue).to(communityExchange).with("community.#");
    }

    /**
     * Difference avec le TP : le TP envoie un simple texte (String).
     * Ici le consommateur est en Node.js : on envoie un objet converti en JSON.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
