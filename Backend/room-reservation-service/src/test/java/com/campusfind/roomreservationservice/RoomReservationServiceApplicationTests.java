package com.campusfind.roomreservationservice;

import com.campusfind.roomreservationservice.dto.request.EquipmentRequest;
import com.campusfind.roomreservationservice.dto.request.LocationRequest;
import com.campusfind.roomreservationservice.dto.request.ReservationRequest;
import com.campusfind.roomreservationservice.dto.request.StudySpaceRequest;
import com.campusfind.roomreservationservice.enums.NoiseLevel;
import com.campusfind.roomreservationservice.enums.SpaceStatus;
import com.campusfind.roomreservationservice.enums.SpaceType;
import com.campusfind.roomreservationservice.client.UserManagementClient;
import com.campusfind.roomreservationservice.client.UserResponse;
import com.campusfind.roomreservationservice.messaging.ReservationEventPublisher;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:reservations;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.rabbitmq.dynamic=false",
        "management.health.rabbit.enabled=false"
})
@AutoConfigureMockMvc
class RoomReservationServiceApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserManagementClient userManagementClient;

    @MockitoBean
    private ReservationEventPublisher eventPublisher;

    @BeforeEach
    void setUpRemoteUser() {
        when(userManagementClient.findById(1L)).thenReturn(new UserResponse(1L, "Jane", "Doe", "jane@campus.tn", "STUDENT", "ACTIVE"));
    }

    @Test
    void managesStudySpacesAndReservationsThroughTheApi() throws Exception {
        MvcResult equipmentResult = mockMvc.perform(post("/api/equipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EquipmentRequest("Projector", "HD projector"))))
                .andExpect(status().isCreated())
                .andReturn();
        long equipmentId = readId(equipmentResult);

        StudySpaceRequest studySpaceRequest = new StudySpaceRequest(
                "Room A",
                8,
                SpaceType.CLASSROOM,
                NoiseLevel.SILENT,
                SpaceStatus.ACTIVE,
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                "Quiet study room",
                new LocationRequest("A", 1, "A101"),
                Set.of(equipmentId)
        );
        MvcResult studySpaceResult = mockMvc.perform(post("/api/study-spaces")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(studySpaceRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipments[0].name").value("Projector"))
                .andReturn();
        long studySpaceId = readId(studySpaceResult);

        ReservationRequest reservationRequest = new ReservationRequest(
                "1",
                LocalDate.now().plusDays(2),
                LocalTime.of(10, 0),
                LocalTime.of(11, 0),
                4,
                null,
                null,
                studySpaceId
        );
        MvcResult reservationResult = mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reservationRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();
        long reservationId = readId(reservationResult);
        verify(userManagementClient).findById(1L);
        verify(eventPublisher).publishConfirmed(any());

        mockMvc.perform(post("/api/reservations/{id}/cancel", reservationId)
                        .param("studentId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        verify(eventPublisher).publishCancelled(any());

        mockMvc.perform(get("/api/study-spaces/{id}", studySpaceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location.roomName").value("A101"));
    }

    @Test
    void exposesOpenApiDocumentationAndSwaggerUi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.info.title").value("CampusFind Room Reservation API"))
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.paths['/api/reservations']").exists())
                .andExpect(jsonPath("$.paths['/api/study-spaces']").exists())
                .andExpect(jsonPath("$.paths['/api/equipments']").exists())
                .andExpect(jsonPath("$.components.securitySchemes['bearer-jwt'].scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0]['bearer-jwt']").exists())
                .andExpect(jsonPath("$.paths['/api/reservations'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/reservations'].post.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/reservations'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/study-spaces'].post.responses['403']").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void returnsProblemDetailsWhenValidationFails() throws Exception {
        mockMvc.perform(post("/api/equipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void exposesActuatorHealthAndInfo() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("Room Reservation Service"));
    }

    @Test
    void exposesMetricsAndDynamicLoggersWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.names").isArray());

        String loggerName = "campusfind.actuator.test";
        try {
            mockMvc.perform(post("/actuator/loggers/{name}", loggerName)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"configuredLevel\":\"DEBUG\"}"))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/actuator/loggers/{name}", loggerName))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.configuredLevel").value("DEBUG"));
        } finally {
            mockMvc.perform(post("/actuator/loggers/{name}", loggerName)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"configuredLevel\":null}"));
        }
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("id").asLong();
    }
}
