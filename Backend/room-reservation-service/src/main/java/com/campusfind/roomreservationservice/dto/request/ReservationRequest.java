package com.campusfind.roomreservationservice.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.time.LocalTime;

public record ReservationRequest(
        @Schema(example = "1") @NotBlank @Pattern(regexp = "\\s*\\d+\\s*", message = "must be the numeric user id") String studentId,
        @Schema(example = "2027-01-20") @NotNull @FutureOrPresent LocalDate reservationDate,
        @Schema(example = "10:00:00", type = "string") @NotNull LocalTime startTime,
        @Schema(example = "12:00:00", type = "string") @NotNull LocalTime endTime,
        @Schema(example = "4") @Min(1) int attendeeCount,
        @Schema(example = "S1") String sessionId,
        @Schema(example = "G1") String groupId,
        @Schema(example = "1") @NotNull Long studySpaceId
) {
}
