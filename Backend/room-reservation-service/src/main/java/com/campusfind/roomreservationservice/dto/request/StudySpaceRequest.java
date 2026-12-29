package com.campusfind.roomreservationservice.dto.request;

import com.campusfind.roomreservationservice.enums.NoiseLevel;
import com.campusfind.roomreservationservice.enums.SpaceStatus;
import com.campusfind.roomreservationservice.enums.SpaceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.Set;

public record StudySpaceRequest(
        @Schema(example = "Salle B-201") @NotBlank String name,
        @Schema(example = "20") @Min(1) int capacity,
        @Schema(example = "CLASSROOM") @NotNull SpaceType spaceType,
        @Schema(example = "SILENT") @NotNull NoiseLevel noiseLevel,
        @Schema(example = "ACTIVE") @NotNull SpaceStatus status,
        @Schema(example = "08:00:00", type = "string") @NotNull LocalTime openingTime,
        @Schema(example = "20:00:00", type = "string") @NotNull LocalTime closingTime,
        @Schema(example = "Salle calme") String description,
        @NotNull @Valid LocationRequest location,
        @Schema(example = "[]") @NotNull Set<Long> equipmentIds
) {
}
