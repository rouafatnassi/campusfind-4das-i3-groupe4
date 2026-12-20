package study_community_service.client;

import study_community_service.dto.CommunityReservationRequest;
import study_community_service.dto.RoomReservationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "room-reservation-service")
public interface RoomReservationClient {
    @PostMapping("/api/reservations")
    RoomReservationResponse createReservation(@RequestBody CommunityReservationRequest request);
}
