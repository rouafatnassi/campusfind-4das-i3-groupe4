package com.campusfind.roomreservationservice.messaging;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ReservationEvent(
        String eventId,
        String eventType,
        LocalDateTime occurredAt,
        Long reservationId,
        String studentId,
        LocalDate reservationDate,
        LocalTime startTime,
        LocalTime endTime,
        Long studySpaceId,
        String sessionId,
        String groupId
) {
}
