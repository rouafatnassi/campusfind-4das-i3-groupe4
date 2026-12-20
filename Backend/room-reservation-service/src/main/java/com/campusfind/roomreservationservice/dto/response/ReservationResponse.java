package com.campusfind.roomreservationservice.dto.response;

import com.campusfind.roomreservationservice.enums.ReservationStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ReservationResponse(
        Long id,
        String studentId,
        LocalDate reservationDate,
        LocalTime startTime,
        LocalTime endTime,
        int attendeeCount,
        ReservationStatus status,
        String sessionId,
        String groupId,
        LocalDateTime createdAt,
        LocalDateTime cancelledAt,
        Long studySpaceId
) {
}
