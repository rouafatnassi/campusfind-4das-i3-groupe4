package com.campusfind.roomreservationservice.service;

import com.campusfind.roomreservationservice.dto.request.ReservationRequest;
import com.campusfind.roomreservationservice.entity.StudySpace;
import com.campusfind.roomreservationservice.enums.NoiseLevel;
import com.campusfind.roomreservationservice.enums.ReservationStatus;
import com.campusfind.roomreservationservice.enums.SpaceStatus;
import com.campusfind.roomreservationservice.enums.SpaceType;
import com.campusfind.roomreservationservice.client.UserManagementClient;
import com.campusfind.roomreservationservice.client.UserResponse;
import com.campusfind.roomreservationservice.messaging.ReservationEventPublisher;
import com.campusfind.roomreservationservice.repository.ReservationRepository;
import com.campusfind.roomreservationservice.repository.StudySpaceRepository;
import com.campusfind.roomreservationservice.service.impl.ReservationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {
    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private StudySpaceRepository studySpaceRepository;

    @Mock
    private UserManagementClient userManagementClient;

    @Mock
    private ReservationEventPublisher eventPublisher;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    private StudySpace studySpace;

    @BeforeEach
    void setUp() {
        studySpace = new StudySpace();
        studySpace.setId(8L);
        studySpace.setName("Library room");
        studySpace.setCapacity(4);
        studySpace.setSpaceType(SpaceType.CLASSROOM);
        studySpace.setNoiseLevel(NoiseLevel.SILENT);
        studySpace.setStatus(SpaceStatus.ACTIVE);
        studySpace.setOpeningTime(LocalTime.of(8, 0));
        studySpace.setClosingTime(LocalTime.of(18, 0));
    }

    @Test
    void createsAReservationWhenSpaceIsAvailable() {
        ReservationRequest request = request(3);
        when(studySpaceRepository.findById(8L)).thenReturn(Optional.of(studySpace));
        when(userManagementClient.findById(1L)).thenReturn(new UserResponse(1L, "Jane", "Doe", "jane@campus.tn", "STUDENT", "ACTIVE"));
        when(reservationRepository
                .existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        8L,
                        request.reservationDate(),
                        ReservationStatus.CONFIRMED,
                        request.endTime(),
                        request.startTime()
                )).thenReturn(false);
        when(reservationRepository.save(any())).thenAnswer(invocation -> {
            var reservation = invocation.<com.campusfind.roomreservationservice.entity.Reservation>getArgument(0);
            reservation.setId(12L);
            return reservation;
        });

        assertEquals(12L, reservationService.create(request).id());
        verify(reservationRepository).save(any());
        verify(userManagementClient).findById(1L);
        verify(eventPublisher).publishConfirmed(any());
    }

    @Test
    void rejectsReservationsThatExceedCapacity() {
        ReservationRequest request = request(5);
        when(studySpaceRepository.findById(8L)).thenReturn(Optional.of(studySpace));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reservationService.create(request)
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void rejectsReservationsForUnknownStudentsWithoutSavingOrPublishing() {
        ReservationRequest request = request(3);
        when(studySpaceRepository.findById(8L)).thenReturn(Optional.of(studySpace));
        when(reservationRepository
                .existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        8L,
                        request.reservationDate(),
                        ReservationStatus.CONFIRMED,
                        request.endTime(),
                        request.startTime()
                )).thenReturn(false);
        when(userManagementClient.findById(1L)).thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reservationService.create(request)
        );

        assertEquals(404, exception.getStatusCode().value());
        verify(reservationRepository, never()).save(any());
        verify(eventPublisher, never()).publishConfirmed(any());
    }

    @Test
    void rejectsNonNumericStudentIdWithoutCallingUserManagement() {
        ReservationRequest request = request("student-1", 3);
        when(studySpaceRepository.findById(8L)).thenReturn(Optional.of(studySpace));
        when(reservationRepository
                .existsByStudySpace_IdAndReservationDateAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        8L,
                        request.reservationDate(),
                        ReservationStatus.CONFIRMED,
                        request.endTime(),
                        request.startTime()
                )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reservationService.create(request)
        );

        assertEquals(400, exception.getStatusCode().value());
        verify(userManagementClient, never()).findById(anyLong());
        verify(reservationRepository, never()).save(any());
    }

    private ReservationRequest request(int attendeeCount) {
        return request("1", attendeeCount);
    }

    private ReservationRequest request(String studentId, int attendeeCount) {
        return new ReservationRequest(
                studentId,
                LocalDate.now().plusDays(2),
                LocalTime.of(10, 0),
                LocalTime.of(11, 0),
                attendeeCount,
                null,
                null,
                8L
        );
    }
}
