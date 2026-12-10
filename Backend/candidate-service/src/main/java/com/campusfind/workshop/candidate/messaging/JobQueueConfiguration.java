package com.campusfind.workshop.candidate.messaging;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JobQueueConfiguration {
    public static final String JOB_QUEUE = "jobQueue";

    @Bean
    Queue jobQueue() {
        return QueueBuilder.durable(JOB_QUEUE).build();
    }
}
