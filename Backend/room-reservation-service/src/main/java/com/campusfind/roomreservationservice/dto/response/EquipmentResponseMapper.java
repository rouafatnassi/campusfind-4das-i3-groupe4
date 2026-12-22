package com.campusfind.roomreservationservice.dto.response;

import com.campusfind.roomreservationservice.entity.Equipment;

public final class EquipmentResponseMapper {
    private EquipmentResponseMapper() {
    }

    public static EquipmentResponse from(Equipment equipment) {
        return new EquipmentResponse(equipment.getId(), equipment.getName(), equipment.getDescription());
    }
}
