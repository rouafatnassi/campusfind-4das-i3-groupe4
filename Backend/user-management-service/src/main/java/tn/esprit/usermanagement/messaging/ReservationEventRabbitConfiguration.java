package tn.esprit.usermanagement.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReservationEventRabbitConfiguration {

    public static final String EXCHANGE = "reservation.events";
    public static final String QUEUE = "user-management.reservation-events.queue";

    @Bean
    TopicExchange reservationEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue userManagementReservationEventsQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    Binding userManagementReservationEventsBinding(
            Queue userManagementReservationEventsQueue,
            TopicExchange reservationEventsExchange
    ) {
        return BindingBuilder.bind(userManagementReservationEventsQueue)
                .to(reservationEventsExchange)
                .with("reservation.*");
    }
}
