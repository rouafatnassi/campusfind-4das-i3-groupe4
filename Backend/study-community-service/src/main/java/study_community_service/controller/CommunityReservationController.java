package study_community_service.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import study_community_service.client.RoomReservationClient;
import study_community_service.dto.CommunityReservationRequest;
import study_community_service.dto.RoomReservationResponse;

import java.net.URI;

@RestController
@RequestMapping("/api/community/reservations")
public class CommunityReservationController {
    private final RoomReservationClient roomReservationClient;

    public CommunityReservationController(RoomReservationClient roomReservationClient) {
        this.roomReservationClient = roomReservationClient;
    }

    @PostMapping
    public ResponseEntity<RoomReservationResponse> createReservation(
            @Valid @RequestBody CommunityReservationRequest request) {
        RoomReservationResponse reservation = roomReservationClient.createReservation(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(reservation.id()).toUri();
        return ResponseEntity.created(location).body(reservation);
    }
}
