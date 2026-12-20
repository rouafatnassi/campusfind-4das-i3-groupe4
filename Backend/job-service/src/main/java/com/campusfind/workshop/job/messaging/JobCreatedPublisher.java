package com.campusfind.workshop.job.messaging;

import com.campusfind.workshop.job.entity.Job;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class JobCreatedPublisher {
    private final RabbitTemplate rabbitTemplate;

    public JobCreatedPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(Job job) {
        String message = "Job created: " + job.getId() + " - " + job.getName();
        rabbitTemplate.convertAndSend(JobQueueConfiguration.JOB_QUEUE, message);
    }
}
