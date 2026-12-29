package com.campusfind.roomreservationservice.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

public record LocationRequest(
        @Schema(example = "B") String block,
        @Schema(example = "2") int floor,
        @Schema(example = "B-201") String roomName
) {
}
