package com.campusfind.roomreservationservice.dto.request;

import com.campusfind.roomreservationservice.enums.NoiseLevel;
import com.campusfind.roomreservationservice.enums.SpaceStatus;
import com.campusfind.roomreservationservice.enums.SpaceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.Set;

public record StudySpaceRequest(
        @NotBlank String name,
        @Min(1) int capacity,
        @NotNull SpaceType spaceType,
        @NotNull NoiseLevel noiseLevel,
        @NotNull SpaceStatus status,
        @NotNull LocalTime openingTime,
        @NotNull LocalTime closingTime,
        String description,
        @NotNull @Valid LocationRequest location,
        @NotNull Set<Long> equipmentIds
) {
}
