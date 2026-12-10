package com.campusfind.roomreservationservice.repository;

import com.campusfind.roomreservationservice.entity.Reservation;
import com.campusfind.roomreservationservice.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByStudentIdOrderByReservationDateAscStartTimeAsc(String studentId);

    boolean existsByStudySpace_Id(Long studySpaceId);

    boolean existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            Long studySpaceId,
            LocalDate reservationDate,
            ReservationStatus status,
            LocalTime endTime,
            LocalTime startTime
    );

    boolean existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
            Long studySpaceId,
            LocalDate reservationDate,
            ReservationStatus status,
            LocalTime endTime,
            LocalTime startTime,
            Long reservationId
    );
}
