package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import study_community_service.dto.DisponibiliteSalleDto;
import study_community_service.dto.ReservationRequest;
import study_community_service.dto.ReservationResponse;

/**
 * Client OpenFeign vers MS2 Room / Space Reservation (atelier 3).
 * Appel par le nom Eureka "room-reservation-service", sans URL en dur.
 *
 * ArchitectureGlobale : "OpenFeign : POST /api/reservations (reservation salle groupe)".
 */
@FeignClient(name = "room-reservation-service")
public interface RoomReservationClient {

    /** Verifie si une salle est libre sur un creneau. */
    @GetMapping("/api/reservations/availability")
    DisponibiliteSalleDto verifierDisponibilite(@RequestParam("salleId") Long salleId,
                                               @RequestParam("debut") String debut,
                                               @RequestParam("fin") String fin);

    /** Reserve la salle pour une seance de revision. */
    @PostMapping("/api/reservations")
    ReservationResponse reserver(@RequestBody ReservationRequest request);
}
