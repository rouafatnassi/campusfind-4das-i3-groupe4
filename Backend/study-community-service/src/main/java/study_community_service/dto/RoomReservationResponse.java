package study_community_service.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record RoomReservationResponse(
        Long id,
        String studentId,
        LocalDate reservationDate,
        LocalTime startTime,
        LocalTime endTime,
        int attendeeCount,
        String status,
        String sessionId,
        String groupId,
        LocalDateTime createdAt,
        LocalDateTime cancelledAt,
        Long studySpaceId
) {
}
