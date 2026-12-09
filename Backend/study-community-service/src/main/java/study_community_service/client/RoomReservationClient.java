
package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import study_community_service.dto.DisponibiliteSalleDto;

@FeignClient(
        name = "room-reservation-service",
        contextId = "roomReservationMockClient",
        url = "${mock.s6.base-url}"
)
public interface RoomReservationClient {

    @GetMapping("/api/reservations/availability")
    DisponibiliteSalleDto verifierDisponibilite(
            @RequestParam("salleId") Long salleId,
            @RequestParam("debut") String debut,
            @RequestParam("fin") String fin
    );
}
