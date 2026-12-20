package com.campusfind.workshop.candidature;

import com.campusfind.workshop.candidature.dto.CandidateDto;
import com.campusfind.workshop.candidature.dto.JobDto;
import com.campusfind.workshop.candidature.feign.CandidateClient;
import com.campusfind.workshop.candidature.feign.JobClient;
import com.campusfind.workshop.candidature.repository.ApplicationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import feign.Response;
import feign.codec.DecodeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:applications-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ApplicationServiceApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CandidateClient candidateClient;

    @MockitoBean
    private JobClient jobClient;

    @BeforeEach
    void resetState() {
        applicationRepository.deleteAll();
        when(candidateClient.findById(1L)).thenReturn(new CandidateDto(
                1L, "Badia", "Abouhdid", "badia@example.com",
                new CandidateDto.AddressDto(1L, "Avenue Habib Bourguiba", "12B", "1001", 1L)));
        when(jobClient.findById(2L)).thenReturn(
                new JobDto(2L, "Java Developer", "Backend role", true, LocalDate.now()));
    }

    @Test
    void createsApplicationAndRejectsDuplicate() throws Exception {
        String request = """
                {"candidateId":1,"jobId":2,"motivation":"I am interested"}
                """;

        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.candidateId").value(1))
                .andExpect(jsonPath("$.jobId").value(2))
                .andExpect(jsonPath("$.applicationDate").isNotEmpty());

        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsFutureDateAndUnavailableJob() throws Exception {
        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":2,"motivation":"Interested","applicationDate":"2999-01-01"}
                                """))
                .andExpect(status().isBadRequest());

        when(jobClient.findById(2L)).thenReturn(
                new JobDto(2L, "Java Developer", "Backend role", false, LocalDate.now()));

        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":2,"motivation":"Interested"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void enrichesApplicationDetailsWithRemoteDtos() throws Exception {
        MvcResult created = mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":2,"motivation":"Interested"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long applicationId = objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/mic3/candidature/applications/{id}", applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidate.firstname").value("Badia"))
                .andExpect(jsonPath("$.candidate.address.candidateId").value(1))
                .andExpect(jsonPath("$.job.name").value("Java Developer"));
    }

    @Test
    void mapsRemoteNotFoundUnavailableAndDecodeFailures() throws Exception {
        Request request = Request.create(Request.HttpMethod.GET, "http://CANDIDAT/mic1/candidates/99",
                Map.of(), new byte[0], StandardCharsets.UTF_8);
        doThrow(remoteException(404)).when(candidateClient).findById(anyLong());
        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":99,"jobId":2,"motivation":"Interested"}
                                """))
                .andExpect(status().isNotFound());

        doThrow(new RetryableException(503, "No service instance available",
                Request.HttpMethod.GET, new Date(), request))
                .when(candidateClient).findById(anyLong());
        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":99,"jobId":2,"motivation":"Interested"}
                                """))
                .andExpect(status().isServiceUnavailable());

        doThrow(new DecodeException(200, "Invalid remote JSON", request))
                .when(candidateClient).findById(anyLong());
        mockMvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":99,"jobId":2,"motivation":"Interested"}
                                """))
                .andExpect(status().isBadGateway());
    }

    private FeignException remoteException(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "http://CANDIDAT/mic1/candidates/99",
                Map.of(), new byte[0], StandardCharsets.UTF_8);
        Response response = Response.builder()
                .status(status)
                .request(request)
                .headers(Map.of())
                .build();
        return FeignException.errorStatus("CandidateClient#findById", response);
    }
}
