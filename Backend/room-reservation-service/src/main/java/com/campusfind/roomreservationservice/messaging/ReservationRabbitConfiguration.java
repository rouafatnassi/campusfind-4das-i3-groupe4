package com.campusfind.roomreservationservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReservationRabbitConfiguration {
    public static final String EXCHANGE = "reservation.events";
    public static final String NOTIFICATIONS_QUEUE = "notifications.queue";

    @Bean
    TopicExchange reservationEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue notificationsQueue() {
        return QueueBuilder.durable(NOTIFICATIONS_QUEUE).build();
    }

    @Bean
    Binding reservationNotificationsBinding(Queue notificationsQueue, TopicExchange reservationEventsExchange) {
        return BindingBuilder.bind(notificationsQueue).to(reservationEventsExchange).with("reservation.#");
    }
}
