package com.campusfind.roomreservationservice.service.impl;

import com.campusfind.roomreservationservice.dto.request.ReservationRequest;
import com.campusfind.roomreservationservice.dto.response.ReservationResponse;
import com.campusfind.roomreservationservice.entity.Reservation;
import com.campusfind.roomreservationservice.entity.StudySpace;
import com.campusfind.roomreservationservice.enums.ReservationStatus;
import com.campusfind.roomreservationservice.client.UserManagementClient;
import com.campusfind.roomreservationservice.client.UserResponse;
import com.campusfind.roomreservationservice.messaging.ReservationEventPublisher;
import com.campusfind.roomreservationservice.repository.ReservationRepository;
import com.campusfind.roomreservationservice.repository.StudySpaceRepository;
import com.campusfind.roomreservationservice.service.ReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@Transactional
public class ReservationServiceImpl implements ReservationService {
    private final ReservationRepository reservationRepository;
    private final StudySpaceRepository studySpaceRepository;
    private final UserManagementClient userManagementClient;
    private final ReservationEventPublisher eventPublisher;

    public ReservationServiceImpl(
            ReservationRepository reservationRepository,
            StudySpaceRepository studySpaceRepository,
            UserManagementClient userManagementClient,
            ReservationEventPublisher eventPublisher
    ) {
        this.reservationRepository = reservationRepository;
        this.studySpaceRepository = studySpaceRepository;
        this.userManagementClient = userManagementClient;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponse> findAll() {
        return reservationRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse findById(Long id) {
        return toResponse(getReservation(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponse> findByStudentId(String studentId) {
        return reservationRepository.findByStudentIdOrderByReservationDateAscStartTimeAsc(studentId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public ReservationResponse create(ReservationRequest request) {
        StudySpace studySpace = getStudySpace(request.studySpaceId());
        validateRequest(request, studySpace, null);
        ensureStudentExists(request.studentId());
        Reservation reservation = new Reservation();
        apply(reservation, request, studySpace);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        ReservationResponse response = toResponse(reservationRepository.save(reservation));
        eventPublisher.publishConfirmed(response);
        return response;
    }

    @Override
    public ReservationResponse update(Long id, ReservationRequest request) {
        Reservation reservation = getReservation(id);
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelled reservations cannot be updated");
        }
        StudySpace studySpace = getStudySpace(request.studySpaceId());
        validateRequest(request, studySpace, id);
        ensureStudentExists(request.studentId());
        apply(reservation, request, studySpace);
        return toResponse(reservationRepository.save(reservation));
    }

    @Override
    public ReservationResponse cancel(Long id, String studentId) {
        Reservation reservation = getReservation(id);
        if (!reservation.isOwnedBy(studentId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Reservation does not belong to this student");
        }
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation is already cancelled");
        }
        reservation.cancel();
        ReservationResponse response = toResponse(reservationRepository.save(reservation));
        eventPublisher.publishCancelled(response);
        return response;
    }

    @Override
    public void delete(Long id) {
        reservationRepository.delete(getReservation(id));
    }

    private void validateRequest(ReservationRequest request, StudySpace studySpace, Long reservationId) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Start time must be before end time");
        }
        Reservation candidate = new Reservation();
        candidate.setReservationDate(request.reservationDate());
        candidate.setStartTime(request.startTime());
        if (candidate.isInPast()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation must start in the future");
        }
        if (!studySpace.isReservable()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study space is not reservable");
        }
        if (!studySpace.canAccommodate(request.attendeeCount())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attendee count exceeds study space capacity");
        }
        if (!studySpace.isOpenDuring(request.startTime(), request.endTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reservation is outside study space opening hours");
        }
        boolean overlaps = reservationId == null
                ? reservationRepository.existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        studySpace.getId(),
                        request.reservationDate(),
                        ReservationStatus.CONFIRMED,
                        request.endTime(),
                        request.startTime()
                )
                : reservationRepository.existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                        studySpace.getId(),
                        request.reservationDate(),
                        ReservationStatus.CONFIRMED,
                        request.endTime(),
                        request.startTime(),
                        reservationId
                );
        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study space is already reserved during this period");
        }
    }

    private void apply(Reservation reservation, ReservationRequest request, StudySpace studySpace) {
        reservation.setStudentId(request.studentId().trim());
        reservation.setReservationDate(request.reservationDate());
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        reservation.setAttendeeCount(request.attendeeCount());
        reservation.setSessionId(request.sessionId());
        reservation.setGroupId(request.groupId());
        reservation.setStudySpace(studySpace);
    }

    private Reservation getReservation(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
    }

    private StudySpace getStudySpace(Long id) {
        return studySpaceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Study space not found"));
    }

    /**
     * Communication synchrone MS2 -> MS1 : vérifie via Feign (GET /api/users/{id},
     * sécurisé par un token Keycloak client_credentials) que l'étudiant existe.
     * Un 404 renvoyé par user-management est traduit en 404 par ApiExceptionHandler.
     */
    private void ensureStudentExists(String studentId) {
        Long userId;
        try {
            userId = Long.parseLong(studentId.trim());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "studentId must be the numeric user id");
        }
        UserResponse user = userManagementClient.findById(userId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found");
        }
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getStudentId(),
                reservation.getReservationDate(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getAttendeeCount(),
                reservation.getStatus(),
                reservation.getSessionId(),
                reservation.getGroupId(),
                reservation.getCreatedAt(),
                reservation.getCancelledAt(),
                reservation.getStudySpace().getId()
        );
    }
}
