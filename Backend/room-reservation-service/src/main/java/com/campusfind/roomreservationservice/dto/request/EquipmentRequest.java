package com.campusfind.roomreservationservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record EquipmentRequest(
        @NotBlank String name,
        String description
) {
}
