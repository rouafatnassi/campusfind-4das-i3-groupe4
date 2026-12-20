package study_community_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study_community_service.client.RoomReservationClient;
import study_community_service.dto.CommunityReservationRequest;
import study_community_service.dto.RoomReservationResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:community-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CommunityReservationControllerTests {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RoomReservationClient roomReservationClient;

    @Test
    void forwardsGroupReservationToRoomService() throws Exception {
        when(roomReservationClient.createReservation(any(CommunityReservationRequest.class)))
                .thenReturn(new RoomReservationResponse(
                        42L, "student-1", LocalDate.now().plusDays(2),
                        LocalTime.of(10, 0), LocalTime.of(11, 0), 4,
                        "CONFIRMED", "session-1", "group-1",
                        LocalDateTime.now(), null, 8L
                ));

        mockMvc.perform(post("/api/community/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentId":"student-1",
                                  "reservationDate":"2999-01-01",
                                  "startTime":"10:00:00",
                                  "endTime":"11:00:00",
                                  "attendeeCount":4,
                                  "sessionId":"session-1",
                                  "groupId":"group-1",
                                  "studySpaceId":8
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/community/reservations/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        verify(roomReservationClient).createReservation(any(CommunityReservationRequest.class));
    }
}
