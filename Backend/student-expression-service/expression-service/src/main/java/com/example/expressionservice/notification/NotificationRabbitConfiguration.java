package com.example.expressionservice.notification;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationRabbitConfiguration {

    @Bean
    TopicExchange notificationExchange(@Value("${notification.rabbit.exchange}") String exchangeName) {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    Queue notificationQueue(@Value("${notification.rabbit.queue}") String queueName) {
        return new Queue(queueName, true);
    }

    @Bean
    Binding notificationBinding(
            Queue notificationQueue,
            TopicExchange notificationExchange,
            @Value("${notification.rabbit.routing-key}") String routingKey
    ) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(routingKey);
    }
}
