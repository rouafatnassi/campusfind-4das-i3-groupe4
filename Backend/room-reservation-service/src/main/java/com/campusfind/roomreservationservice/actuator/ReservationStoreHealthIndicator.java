package com.campusfind.roomreservationservice.actuator;

import com.campusfind.roomreservationservice.repository.ReservationRepository;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class ReservationStoreHealthIndicator implements HealthIndicator {
    private final ReservationRepository reservationRepository;

    public ReservationStoreHealthIndicator(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Override
    public Health health() {
        return Health.up()
                .withDetail("reservationCount", reservationRepository.count())
                .build();
    }
}
