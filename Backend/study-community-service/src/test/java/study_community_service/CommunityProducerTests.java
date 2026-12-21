package study_community_service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import study_community_service.config.RabbitMQConfig;
import study_community_service.dto.CommunityEvent;
import study_community_service.producer.CommunityProducer;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Tests unitaires du producteur : RabbitTemplate est simule (pas besoin de RabbitMQ). */
class CommunityProducerTests {

    @Test
    void publieNewGroupActivityDansCommunityEvents() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        new CommunityProducer(rabbit).publier("session.created", List.of("2", "3", "2"), 4L, "Nouvelle seance");

        ArgumentCaptor<CommunityEvent> captor = ArgumentCaptor.forClass(CommunityEvent.class);
        verify(rabbit).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.CLE_ACTIVITE), captor.capture());

        CommunityEvent evt = captor.getValue();
        Assertions.assertEquals("NewGroupActivity", evt.eventType());
        Assertions.assertEquals("study-community-service", evt.sourceService());
        Assertions.assertEquals(List.of("2", "3"), evt.recipientIds());
        Assertions.assertEquals("4", evt.payload().ressourceId());
        Assertions.assertEquals("session.created", evt.payload().action());
        Assertions.assertNotNull(evt.eventId());
    }

    @Test
    void uneSeanceAnnuleePublieGroupSessionCancelled() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        new CommunityProducer(rabbit).envoyerNotification("session.cancelled", "2", 4L, "Seance annulee");

        ArgumentCaptor<CommunityEvent> captor = ArgumentCaptor.forClass(CommunityEvent.class);
        verify(rabbit).convertAndSend(eq(RabbitMQConfig.EXCHANGE), eq(RabbitMQConfig.CLE_SEANCE_ANNULEE), captor.capture());
        Assertions.assertEquals("GroupSessionCancelled", captor.getValue().eventType());
        Assertions.assertEquals("IMPORTANTE", captor.getValue().payload().priorite());
    }

    @Test
    void aucunDestinataireAucunMessage() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        new CommunityProducer(rabbit).publier("message.created", List.of(), 1L, "Salut");
        verify(rabbit, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void rabbitArreteNeFaitPasEchouerLeCrud() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        doThrow(new AmqpConnectException(new RuntimeException("Connection refused")))
                .when(rabbit).convertAndSend(anyString(), anyString(), any(Object.class));
        Assertions.assertDoesNotThrow(() ->
                new CommunityProducer(rabbit).envoyerNotification("message.created", "1", 1L, "Salut"));
    }
}
