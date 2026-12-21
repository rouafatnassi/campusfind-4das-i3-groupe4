
package lostfoundservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "lostfound.events";
    public static final String NOTIFICATION_QUEUE = "notifications.queue";

    public static final String CLE_ANNONCE_PERDUE =
            "lostfound.annonce.perdue";

    public static final String CLE_ANNONCE_TROUVEE =
            "lostfound.annonce.trouvee";

    @Bean
    public TopicExchange lostFoundExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationQueue() {
        return new Queue(NOTIFICATION_QUEUE, true);
    }

    @Bean
    public Binding notificationBinding(
            Queue notificationQueue,
            TopicExchange lostFoundExchange) {

        return BindingBuilder
                .bind(notificationQueue)
                .to(lostFoundExchange)
                .with("lostfound.#");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
