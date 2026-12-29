package com.campusfind.roomreservationservice.messaging;

import com.campusfind.roomreservationservice.dto.response.ReservationResponse;
import com.campusfind.roomreservationservice.enums.ReservationStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationEventPublisherTest {
    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private ReservationEventPublisher eventPublisher;

    @Test
    void doesNotFailWhenRabbitMqIsUnavailable() throws Exception {
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        doThrow(new AmqpException("RabbitMQ is down")).when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));

        assertDoesNotThrow(() -> eventPublisher.publishConfirmed(reservation()));

        verify(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class));
    }

    private ReservationResponse reservation() {
        return new ReservationResponse(
                12L, "1", LocalDate.now().plusDays(2), LocalTime.of(10, 0), LocalTime.of(11, 0),
                3, ReservationStatus.CONFIRMED, null, null, LocalDateTime.now(), null, 8L
        );
    }
}
