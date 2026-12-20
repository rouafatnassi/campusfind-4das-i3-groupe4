package com.campusfind.roomreservationservice.dto.response;

import com.campusfind.roomreservationservice.enums.NoiseLevel;
import com.campusfind.roomreservationservice.enums.SpaceStatus;
import com.campusfind.roomreservationservice.enums.SpaceType;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record StudySpaceResponse(
        Long id,
        String name,
        int capacity,
        SpaceType spaceType,
        NoiseLevel noiseLevel,
        SpaceStatus status,
        LocalTime openingTime,
        LocalTime closingTime,
        String description,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocationResponse location,
        List<EquipmentResponse> equipments
) {
    public record LocationResponse(String block, int floor, String roomName) {
    }
}
