package com.campusfind.roomreservationservice.repository;

import com.campusfind.roomreservationservice.entity.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
}
