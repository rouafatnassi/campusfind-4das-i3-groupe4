package study_community_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import study_community_service.dto.ReservationSalleRequest;
import study_community_service.dto.ReservationSalleResponse;
import study_community_service.dto.SalleDto;

import java.util.List;

/**
 * Client OpenFeign vers MS2 Room Reservation (atelier 3).
 * Appel par le nom Eureka "room-reservation-service", sans URL en dur.
 * Les chemins et les champs sont ceux des controleurs de Room Reservation.
 */
@FeignClient(name = "room-reservation-service")
public interface RoomReservationClient {

    /** Reserve la salle d'une seance : 201 + CONFIRMED, ou 409 / 400 / 404. */
    @PostMapping("/api/reservations")
    ReservationSalleResponse reserver(@RequestBody ReservationSalleRequest request);

    /** Libere la salle quand la seance est annulee ou supprimee. */
    @PostMapping("/api/reservations/{id}/cancel")
    ReservationSalleResponse annuler(@PathVariable("id") Long id, @RequestParam("studentId") String studentId);

    /** Une salle d'etude (nom, capacite, statut, horaires). */
    @GetMapping("/api/study-spaces/{id}")
    SalleDto salle(@PathVariable("id") Long id);

    /** Toutes les reservations (pour verifier si une salle est libre sur un creneau). */
    @GetMapping("/api/reservations")
    List<ReservationSalleResponse> reservations();
}
