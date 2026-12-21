package com.campusfind.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ConfigServerApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesRoomReservationConfiguration() throws Exception {
        mockMvc.perform(get("/room-reservation-service/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("room-reservation-service"))
                .andExpect(jsonPath("$.propertySources[0].source['server.port']").value("${SERVER_PORT:8082}"))
                .andExpect(jsonPath("$.propertySources[0].source['eureka.instance.prefer-ip-address']").value("true"));
    }
}
