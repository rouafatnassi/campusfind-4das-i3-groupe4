package com.campusfind.workshop.candidate.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class JobCreatedListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(JobCreatedListener.class);

    @RabbitListener(queues = JobQueueConfiguration.JOB_QUEUE)
    public void receive(String message) {
        LOGGER.info("Received job notification: {}", message);
    }
}
