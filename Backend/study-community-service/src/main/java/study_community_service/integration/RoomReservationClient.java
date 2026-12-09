
package study_community_service.integration;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;

@FeignClient(
        name = "room-reservation-service",
        contextId = "roomReservationIntegrationClient"
)
public interface RoomReservationClient {

    @GetMapping("/api/reservations/availability")
    Availability availability(
            @RequestParam("salleId") Long salleId,
            @RequestParam("debut") LocalDateTime debut,
            @RequestParam("fin") LocalDateTime fin
    );

    record Availability(Long salleId, boolean disponible) {}
}
