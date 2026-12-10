package study_community_service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import study_community_service.config.RabbitMQConfig;
import study_community_service.dto.NotificationMessage;
import study_community_service.producer.CommunityProducer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Tests unitaires du producteur : RabbitTemplate est simule (pas besoin de RabbitMQ). */
class CommunityProducerTests {

    @Test
    void envoieLeMessageDansNotificationsQueue() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        new CommunityProducer(rabbit).envoyerNotification("session.created", "amine.benali", 4L, "Nouvelle seance");

        ArgumentCaptor<NotificationMessage> captor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(rabbit).convertAndSend(eq(RabbitMQConfig.NOTIFICATION_QUEUE), captor.capture());

        NotificationMessage msg = captor.getValue();
        Assertions.assertEquals("community.session.created", msg.eventType());
        Assertions.assertEquals("amine.benali", msg.recipientId());
        Assertions.assertEquals(4L, msg.resourceId());
        Assertions.assertNotNull(msg.eventId());
    }

    @Test
    void rabbitArreteNeFaitPasEchouerLeCrud() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        doThrow(new AmqpConnectException(new RuntimeException("Connection refused")))
                .when(rabbit).convertAndSend(eq(RabbitMQConfig.NOTIFICATION_QUEUE), any(Object.class));
        Assertions.assertDoesNotThrow(() ->
                new CommunityProducer(rabbit).envoyerNotification("message.created", "roua", 1L, "Salut"));
    }
}
