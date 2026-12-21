package com.campusfind.roomreservationservice.entity;

import com.campusfind.roomreservationservice.enums.ReservationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "reservation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String studentId;

    @Column(nullable = false)
    private LocalDate reservationDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Column(nullable = false)
    private int attendeeCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    private String sessionId;

    private String groupId;

    private LocalDateTime createdAt;

    private LocalDateTime cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_space_id", nullable = false)
    private StudySpace studySpace;

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = ReservationStatus.CONFIRMED;
        }
    }

    public boolean overlaps(LocalDate date, LocalTime start, LocalTime end) {
        return reservationDate.equals(date) && startTime.isBefore(end) && endTime.isAfter(start);
    }

    public boolean isOwnedBy(String candidateStudentId) {
        return Objects.equals(studentId, candidateStudentId);
    }

    public boolean isInPast() {
        return reservationDate.isBefore(LocalDate.now())
                || (reservationDate.equals(LocalDate.now()) && !startTime.isAfter(LocalTime.now()));
    }

    public void cancel() {
        if (status == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Reservation is already cancelled");
        }
        status = ReservationStatus.CANCELLED;
        cancelledAt = LocalDateTime.now();
    }
}