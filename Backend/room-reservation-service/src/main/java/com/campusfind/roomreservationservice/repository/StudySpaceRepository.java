package com.campusfind.roomreservationservice.repository;

import com.campusfind.roomreservationservice.entity.StudySpace;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudySpaceRepository extends JpaRepository<StudySpace, Long> {
    boolean existsByEquipments_Id(Long equipmentId);
}
