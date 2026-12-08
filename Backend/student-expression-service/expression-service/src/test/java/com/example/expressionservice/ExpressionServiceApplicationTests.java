package com.example.expressionservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExpressionServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void managesPublicationLifecycle() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/publications")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 42,
                                  "contenu": "First test publication",
                                  "estAnonyme": false,
                                  "categorie": "EXPERIENCE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String location = created.getResponse().getHeader("Location");
        assertTrue(location != null && !location.isBlank());

        String found = mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(found.contains("\"auteurId\":42"));
        assertTrue(found.contains("\"statut\":\"PUBLISHED\""));

        String updated = mockMvc.perform(put(location)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "contenu": "Updated publication",
                                  "estAnonyme": true,
                                  "categorie": "CONSEIL"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(updated.contains("\"contenu\":\"Updated publication\""));
        assertTrue(updated.contains("\"categorie\":\"CONSEIL\""));

        mockMvc.perform(delete(location)).andExpect(status().isNoContent());
        mockMvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsPublicationWithoutRequiredFields() throws Exception {
        mockMvc.perform(post("/api/publications")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": null,
                                  "contenu": " ",
                                  "estAnonyme": null,
                                  "categorie": null
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

}
