package com.campusfind.roomreservationservice.dto.request;

public record LocationRequest(
        String block,
        int floor,
        String roomName
) {
}
