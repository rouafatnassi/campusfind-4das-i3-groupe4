package com.campusfind.roomreservationservice.service.impl;

import com.campusfind.roomreservationservice.dto.request.LocationRequest;
import com.campusfind.roomreservationservice.dto.request.StudySpaceRequest;
import com.campusfind.roomreservationservice.dto.response.EquipmentResponseMapper;
import com.campusfind.roomreservationservice.dto.response.StudySpaceResponse;
import com.campusfind.roomreservationservice.entity.Equipment;
import com.campusfind.roomreservationservice.entity.Location;
import com.campusfind.roomreservationservice.entity.StudySpace;
import com.campusfind.roomreservationservice.repository.EquipmentRepository;
import com.campusfind.roomreservationservice.repository.ReservationRepository;
import com.campusfind.roomreservationservice.repository.StudySpaceRepository;
import com.campusfind.roomreservationservice.service.StudySpaceService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class StudySpaceServiceImpl implements StudySpaceService {
    private final StudySpaceRepository studySpaceRepository;
    private final EquipmentRepository equipmentRepository;
    private final ReservationRepository reservationRepository;

    public StudySpaceServiceImpl(
            StudySpaceRepository studySpaceRepository,
            EquipmentRepository equipmentRepository,
            ReservationRepository reservationRepository
    ) {
        this.studySpaceRepository = studySpaceRepository;
        this.equipmentRepository = equipmentRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudySpaceResponse> findAll() {
        return studySpaceRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StudySpaceResponse findById(Long id) {
        return toResponse(getStudySpace(id));
    }

    @Override
    public StudySpaceResponse create(StudySpaceRequest request) {
        StudySpace studySpace = new StudySpace();
        apply(studySpace, request);
        return toResponse(studySpaceRepository.save(studySpace));
    }

    @Override
    public StudySpaceResponse update(Long id, StudySpaceRequest request) {
        StudySpace studySpace = getStudySpace(id);
        apply(studySpace, request);
        return toResponse(studySpaceRepository.save(studySpace));
    }

    @Override
    public void delete(Long id) {
        StudySpace studySpace = getStudySpace(id);
        if (reservationRepository.existsByStudySpace_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study space has reservations");
        }
        studySpaceRepository.delete(studySpace);
    }

    private StudySpace getStudySpace(Long id) {
        return studySpaceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Study space not found"));
    }

    private void apply(StudySpace studySpace, StudySpaceRequest request) {
        if (!request.openingTime().isBefore(request.closingTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Opening time must be before closing time");
        }
        studySpace.setName(request.name().trim());
        studySpace.setCapacity(request.capacity());
        studySpace.setSpaceType(request.spaceType());
        studySpace.setNoiseLevel(request.noiseLevel());
        studySpace.setStatus(request.status());
        studySpace.setOpeningTime(request.openingTime());
        studySpace.setClosingTime(request.closingTime());
        studySpace.setDescription(request.description());
        studySpace.setLocation(toLocation(request.location()));
        studySpace.setEquipments(loadEquipments(request));
    }

    private List<Equipment> loadEquipments(StudySpaceRequest request) {
        List<Equipment> equipments = equipmentRepository.findAllById(request.equipmentIds());
        if (equipments.size() != request.equipmentIds().size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "One or more equipment IDs do not exist");
        }
        return new ArrayList<>(equipments);
    }

    private Location toLocation(LocationRequest location) {
        return new Location(location.block(), location.floor(), location.roomName());
    }

    private StudySpaceResponse toResponse(StudySpace studySpace) {
        StudySpaceResponse.LocationResponse location = studySpace.getLocation() == null
                ? null
                : new StudySpaceResponse.LocationResponse(
                        studySpace.getLocation().getBlock(),
                        studySpace.getLocation().getFloor(),
                        studySpace.getLocation().getRoomName()
                );
        return new StudySpaceResponse(
                studySpace.getId(),
                studySpace.getName(),
                studySpace.getCapacity(),
                studySpace.getSpaceType(),
                studySpace.getNoiseLevel(),
                studySpace.getStatus(),
                studySpace.getOpeningTime(),
                studySpace.getClosingTime(),
                studySpace.getDescription(),
                studySpace.getCreatedAt(),
                studySpace.getUpdatedAt(),
                location,
                studySpace.getEquipments().stream().map(EquipmentResponseMapper::from).toList()
        );
    }
}
