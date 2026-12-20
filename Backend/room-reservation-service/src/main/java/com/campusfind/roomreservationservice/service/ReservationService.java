package com.campusfind.roomreservationservice.service;

import com.campusfind.roomreservationservice.dto.request.ReservationRequest;
import com.campusfind.roomreservationservice.dto.response.ReservationResponse;

import java.util.List;

public interface ReservationService {
    List<ReservationResponse> findAll();

    ReservationResponse findById(Long id);

    List<ReservationResponse> findByStudentId(String studentId);

    ReservationResponse create(ReservationRequest request);

    ReservationResponse update(Long id, ReservationRequest request);

    ReservationResponse cancel(Long id, String studentId);

    void delete(Long id);
}
