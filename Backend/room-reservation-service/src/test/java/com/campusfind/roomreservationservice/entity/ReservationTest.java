package com.campusfind.roomreservationservice.entity;

import com.campusfind.roomreservationservice.enums.ReservationStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationTest {
    @Test
    void detectsOverlappingTimesOnTheSameDate() {
        Reservation reservation = reservation(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0));

        assertTrue(reservation.overlaps(LocalDate.now().plusDays(1), LocalTime.of(10, 30), LocalTime.of(11, 30)));
        assertFalse(reservation.overlaps(LocalDate.now().plusDays(1), LocalTime.of(11, 0), LocalTime.of(12, 0)));
        assertFalse(reservation.overlaps(LocalDate.now().plusDays(2), LocalTime.of(10, 30), LocalTime.of(11, 30)));
    }

    @Test
    void cancelSetsStatusAndCannotBeRepeated() {
        Reservation reservation = reservation(LocalDate.now().plusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0));
        reservation.setStatus(ReservationStatus.CONFIRMED);

        reservation.cancel();

        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertTrue(reservation.getCancelledAt() != null);
        assertThrows(IllegalStateException.class, reservation::cancel);
    }

    private Reservation reservation(LocalDate date, LocalTime start, LocalTime end) {
        Reservation reservation = new Reservation();
        reservation.setReservationDate(date);
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        return reservation;
    }
}
