package com.example.expressionservice;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.example.expressionservice.user.UserManagementClient;

import java.nio.charset.StandardCharsets;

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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @MockitoBean
    private UserManagementClient userManagementClient;

    @BeforeEach
    void clearDatabase() {
        jdbcTemplate.update("DELETE FROM signalements");
        jdbcTemplate.update("DELETE FROM reactions");
        jdbcTemplate.update("DELETE FROM commentaires");
        jdbcTemplate.update("DELETE FROM publications");
    }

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
        Mockito.verify(userManagementClient).getUserById(42L);
        String location = created.getResponse().getHeader("Location");
        assertTrue(location != null && !location.isBlank());

        String found = mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertTrue(found.contains("\"auteurId\":42"));
        assertTrue(found.contains("\"statut\":\"PUBLISHED\""));

        mockMvc.perform(get("/api/publications?page=0&size=101"))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("\"size\":100")));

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

    @Test
    void anonymousPublicationDoesNotExposeItsAuthor() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/publications")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 42,
                                  "contenu": "Publication anonyme",
                                  "estAnonyme": true,
                                  "categorie": "EXPERIENCE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        mockMvc.perform(get(created.getResponse().getHeader("Location")))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("\"auteurId\":null")));
    }

    @Test
    void managesCommentsAndNestedReplies() throws Exception {
        String publication = createPublication();
        String commentsPath = publication + "/commentaires";

        MvcResult rootComment = mockMvc.perform(post(commentsPath)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 10,
                                  "contenu": "Commentaire principal"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String rootLocation = rootComment.getResponse().getHeader("Location");
        long rootId = idFromLocation(rootLocation);

        MvcResult reply = mockMvc.perform(post(commentsPath)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 11,
                                  "contenu": "Réponse",
                                  "parentCommentaireId": %d
                                }
                                """.formatted(rootId)))
                .andExpect(status().isCreated())
                .andReturn();
        String replyLocation = reply.getResponse().getHeader("Location");
        String replyBody = reply.getResponse().getContentAsString();
        assertTrue(replyBody.contains("\"parentCommentaireId\":" + rootId));
        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
        Mockito.verify(rabbitTemplate, Mockito.times(2)).send(
                ArgumentMatchers.eq("campusfind.notifications"),
                ArgumentMatchers.eq("PostCommented"),
                messageCaptor.capture()
        );
        String eventJson = new String(messageCaptor.getAllValues().getFirst().getBody(), StandardCharsets.UTF_8);
        assertTrue(eventJson.contains("\"sourceService\":\"expression-service\""));
        assertTrue(eventJson.contains("\"eventType\":\"PostCommented\""));
        assertTrue(eventJson.contains("\"recipientIds\":["));
        assertTrue(eventJson.contains("\"commenterId\":10"));

        mockMvc.perform(get(commentsPath))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("Commentaire principal")));

        mockMvc.perform(put(rootLocation)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "contenu": "Commentaire modifié"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("Commentaire modifié")));

        mockMvc.perform(delete(rootLocation)).andExpect(status().isNoContent());
        mockMvc.perform(get(rootLocation)).andExpect(status().isNotFound());
        mockMvc.perform(get(replyLocation)).andExpect(status().isNotFound());
    }

    @Test
    void enforcesOneReactionPerUserAndSupportsChangingIt() throws Exception {
        String publication = createPublication();
        String reactionsPath = publication + "/reactions";
        String reaction = """
                {
                  "utilisateurId": 21,
                  "type": "LIKE"
                }
                """;

        mockMvc.perform(post(reactionsPath).contentType(APPLICATION_JSON).content(reaction))
                .andExpect(status().isCreated());
        mockMvc.perform(post(reactionsPath).contentType(APPLICATION_JSON).content(reaction))
                .andExpect(status().isConflict());
        mockMvc.perform(put(reactionsPath + "/21")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "type": "SUPPORT"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("\"type\":\"SUPPORT\"")));
        mockMvc.perform(get(reactionsPath))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String body = result.getResponse().getContentAsString();
                    assertTrue(body.contains("\"totalElements\":1"));
                    assertTrue(body.contains("\"type\":\"SUPPORT\""));
                });
        mockMvc.perform(delete(reactionsPath + "/21")).andExpect(status().isNoContent());
        mockMvc.perform(delete(reactionsPath + "/21")).andExpect(status().isNotFound());
    }

    @Test
    void reportsCanBeResolvedAndModeratedContentCanBeRestored() throws Exception {
        String publication = createPublication();
        long publicationId = idFromLocation(publication);
        String reportPath = "/api/signalements";

        MvcResult comment = mockMvc.perform(post(publication + "/commentaires")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 31,
                                  "contenu": "Commentaire à modérer"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String commentLocation = comment.getResponse().getHeader("Location");
        long commentId = idFromLocation(commentLocation);
        MvcResult reply = mockMvc.perform(post(publication + "/commentaires")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 33,
                                  "contenu": "Réponse à masquer",
                                  "parentCommentaireId": %d
                                }
                                """.formatted(commentId)))
                .andExpect(status().isCreated())
                .andReturn();
        String replyLocation = reply.getResponse().getHeader("Location");
        MvcResult commentReport = mockMvc.perform(post(reportPath)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 32,
                                  "commentaireId": %d,
                                  "motif": "Commentaire inapproprié"
                                }
                                """.formatted(commentId)))
                .andExpect(status().isCreated())
                .andReturn();
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        commentReport.getResponse().getHeader("Location") + "/moderation")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "statut": "RESOLVED",
                                  "masquerContenu": true
                                }
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(get(commentLocation)).andExpect(status().isNotFound());
        mockMvc.perform(get(publication + "/commentaires"))
                                .andExpect(status().isOk())
                                .andExpect(result -> assertTrue(!result.getResponse().getContentAsString()
                                        .contains("Réponse à masquer")));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                                        "/api/signalements/moderation/commentaires/" + commentId + "/visibilite")
                                        .contentType(APPLICATION_JSON)
                                        .content("""
                                                {
                                                  "visibilite": "VISIBLE"
                                                }
                                                """))
                                .andExpect(status().isNoContent());
        mockMvc.perform(get(replyLocation)).andExpect(status().isOk());

        MvcResult report = mockMvc.perform(post(reportPath)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 30,
                                  "publicationId": %d,
                                  "motif": "Contenu inapproprié"
                                }
                                """.formatted(publicationId)))
                .andExpect(status().isCreated())
                .andReturn();
        String reportLocation = report.getResponse().getHeader("Location");
        mockMvc.perform(get(reportPath))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("\"statut\":\"PENDING\"")));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        reportLocation + "/moderation")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "statut": "RESOLVED",
                                  "masquerContenu": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(result -> assertTrue(result.getResponse().getContentAsString()
                        .contains("\"statut\":\"RESOLVED\"")));
        mockMvc.perform(get(publication)).andExpect(status().isNotFound());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                        "/api/signalements/moderation/publications/" + publicationId + "/visibilite")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "visibilite": "VISIBLE"
                                }
                                """))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(publication)).andExpect(status().isOk());
    }

    @Test
    void requiresAReportToTargetExactlyOneResource() throws Exception {
        mockMvc.perform(post("/api/signalements")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 30,
                                  "motif": "Signalement invalide"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private String createPublication() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/publications")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "auteurId": 42,
                                  "contenu": "Publication pour les tests",
                                  "estAnonyme": false,
                                  "categorie": "DISCUSSION"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getHeader("Location");
    }

    private long idFromLocation(String location) {
        String id = location.substring(location.lastIndexOf('/') + 1);
        assertTrue(id.matches("\\d+"), "Location doit contenir l'identifiant de la ressource");
        return Long.parseLong(id);
    }
}
