package com.campusfind.roomreservationservice.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.time.LocalTime;

public record ReservationRequest(
        @NotBlank @Pattern(regexp = "\\s*\\d+\\s*", message = "must be the numeric user id") String studentId,
        @NotNull @FutureOrPresent LocalDate reservationDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @Min(1) int attendeeCount,
        String sessionId,
        String groupId,
        @NotNull Long studySpaceId
) {
}
