package com.campusfind.roomreservationservice.service;

import com.campusfind.roomreservationservice.dto.request.StudySpaceRequest;
import com.campusfind.roomreservationservice.dto.response.StudySpaceResponse;

import java.util.List;

public interface StudySpaceService {
    List<StudySpaceResponse> findAll();

    StudySpaceResponse findById(Long id);

    StudySpaceResponse create(StudySpaceRequest request);

    StudySpaceResponse update(Long id, StudySpaceRequest request);

    void delete(Long id);
}
