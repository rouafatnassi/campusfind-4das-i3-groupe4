package com.campusfind.roomreservationservice.entity;

import com.campusfind.roomreservationservice.enums.NoiseLevel;
import com.campusfind.roomreservationservice.enums.SpaceStatus;
import com.campusfind.roomreservationservice.enums.SpaceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "study_space")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StudySpace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SpaceType spaceType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NoiseLevel noiseLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SpaceStatus status;

    @Column(nullable = false)
    private LocalTime openingTime;

    @Column(nullable = false)
    private LocalTime closingTime;

    @Column(length = 1000)
    private String description;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Embedded
    private Location location;

    @ManyToMany
    @JoinTable(
            name = "study_space_equipment",
            joinColumns = @JoinColumn(name = "study_space_id"),
            inverseJoinColumns = @JoinColumn(name = "equipment_id")
    )
    private List<Equipment> equipments = new ArrayList<>();

    @PrePersist
    void setCreatedAt() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void setUpdatedAt() {
        updatedAt = LocalDateTime.now();
    }

    public boolean isReservable() {
        return status == SpaceStatus.ACTIVE
                && openingTime != null
                && closingTime != null
                && openingTime.isBefore(closingTime);
    }

    public boolean isOpenDuring(LocalTime start, LocalTime end) {
        return isReservable()
                && start != null
                && end != null
                && !start.isBefore(openingTime)
                && !end.isAfter(closingTime)
                && start.isBefore(end);
    }

    public boolean canAccommodate(int attendeeCount) {
        return attendeeCount > 0 && attendeeCount <= capacity;
    }
}