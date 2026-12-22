package com.campusfind.roomreservationservice.service.impl;

import com.campusfind.roomreservationservice.dto.request.EquipmentRequest;
import com.campusfind.roomreservationservice.dto.response.EquipmentResponse;
import com.campusfind.roomreservationservice.dto.response.EquipmentResponseMapper;
import com.campusfind.roomreservationservice.entity.Equipment;
import com.campusfind.roomreservationservice.repository.EquipmentRepository;
import com.campusfind.roomreservationservice.repository.StudySpaceRepository;
import com.campusfind.roomreservationservice.service.EquipmentService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class EquipmentServiceImpl implements EquipmentService {
    private final EquipmentRepository equipmentRepository;
    private final StudySpaceRepository studySpaceRepository;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository, StudySpaceRepository studySpaceRepository) {
        this.equipmentRepository = equipmentRepository;
        this.studySpaceRepository = studySpaceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAll().stream().map(EquipmentResponseMapper::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentResponse findById(Long id) {
        return EquipmentResponseMapper.from(getEquipment(id));
    }

    @Override
    public EquipmentResponse create(EquipmentRequest request) {
        Equipment equipment = new Equipment();
        apply(equipment, request);
        return EquipmentResponseMapper.from(equipmentRepository.save(equipment));
    }

    @Override
    public EquipmentResponse update(Long id, EquipmentRequest request) {
        Equipment equipment = getEquipment(id);
        apply(equipment, request);
        return EquipmentResponseMapper.from(equipmentRepository.save(equipment));
    }

    @Override
    public void delete(Long id) {
        Equipment equipment = getEquipment(id);
        if (studySpaceRepository.existsByEquipments_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Equipment is assigned to a study space");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found"));
    }

    private void apply(Equipment equipment, EquipmentRequest request) {
        equipment.setName(request.name().trim());
        equipment.setDescription(request.description());
    }
}
