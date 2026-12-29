package com.campusfind.roomreservationservice.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record EquipmentRequest(
        @Schema(example = "Projecteur") @NotBlank String name,
        @Schema(example = "Projecteur HD") String description
) {
}
