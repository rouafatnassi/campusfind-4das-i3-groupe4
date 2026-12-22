package tn.campusfind.campusissues.web;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
		"app.security.demo-mode=true",
		"app.security.demo-admin-ids=2"
})
class DemoModeSecurityTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RabbitTemplate rabbitTemplate;

	@Test
	void demoModeUsesConfiguredAdminIdAndEnforcesStudentRules() throws Exception {
		mockMvc.perform(get("/api/issues/me").header("X-Student-Id", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(1))
				.andExpect(jsonPath("$.isAdmin").value(false))
				.andExpect(jsonPath("$.demoMode").value(true));

		mockMvc.perform(get("/api/issues/me").header("X-Student-Id", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(2))
				.andExpect(jsonPath("$.role").value("ADMIN"))
				.andExpect(jsonPath("$.isAdmin").value(true));

		String created = mockMvc.perform(post("/api/issues")
						.header("X-Student-Id", "1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"spaceId":1,"title":"Broken chair","description":"Leg is loose","type":"EQUIPMENT"}
								"""))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String id = extractId(created);

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.header("X-Student-Id", "1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"IN_PROGRESS","note":"Trying self update"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.header("X-Student-Id", "2")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"IN_PROGRESS","note":"Technician notified"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"));
	}

	@Test
	void invalidBearerTokenNeverFallsBackToDemoHeader() throws Exception {
		mockMvc.perform(get("/api/issues")
						.header("Authorization", "Bearer not-a-valid-jwt")
						.header("X-Student-Id", "2"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void missingCredentialsStillReturnsUnauthorizedInDemoMode() throws Exception {
		mockMvc.perform(get("/api/issues"))
				.andExpect(status().isUnauthorized());
	}

	private static String extractId(String json) {
		int marker = json.indexOf("\"id\":");
		int start = marker + 5;
		int end = start;
		while (end < json.length() && Character.isDigit(json.charAt(end))) {
			end++;
		}
		return json.substring(start, end);
	}
}
