package com.campusfind.roomreservationservice.service;

import com.campusfind.roomreservationservice.dto.request.EquipmentRequest;
import com.campusfind.roomreservationservice.dto.response.EquipmentResponse;

import java.util.List;

public interface EquipmentService {
    List<EquipmentResponse> findAll();

    EquipmentResponse findById(Long id);

    EquipmentResponse create(EquipmentRequest request);

    EquipmentResponse update(Long id, EquipmentRequest request);

    void delete(Long id);
}
