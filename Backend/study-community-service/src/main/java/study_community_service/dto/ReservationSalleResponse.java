package study_community_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** DTO distant : reponse de MS2 (ReservationResponse). status vaut CONFIRMED ou CANCELLED. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservationSalleResponse(Long id, String studentId, String reservationDate, String startTime,
                                       String endTime, String status, Long studySpaceId) {
}
