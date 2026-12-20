package com.campusfind.workshop.candidate;

import com.campusfind.workshop.candidate.repository.CandidateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.datasource.url=jdbc:h2:mem:candidates-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CandidateServiceApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CandidateRepository candidateRepository;

    @BeforeEach
    void clearCandidates() {
        candidateRepository.deleteAll();
    }

    @Test
    void createsCandidateAndReturnsExpectedFeignPayload() throws Exception {
        mockMvc.perform(post("/mic1/candidates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstname":"Badia",
                                  "lastname":"Abouhdid",
                                  "email":"badia@example.com",
                                  "address":{
                                    "street":"Avenue Habib Bourguiba",
                                    "houseNumber":"12B",
                                    "zipCode":"1001"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.address.id").value(1))
                .andExpect(jsonPath("$.address.street").value("Avenue Habib Bourguiba"))
                .andExpect(jsonPath("$.address.candidateId").value(1));

        mockMvc.perform(get("/mic1/candidates/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstname").value("Badia"))
                .andExpect(jsonPath("$.address.houseNumber").value("12B"));
    }
}
