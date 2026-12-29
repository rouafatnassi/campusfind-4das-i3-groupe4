package tn.campusfind.campusissues.web;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Date;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(IssueApiTest.TestJwtConfig.class)
class IssueApiTest {

	private static final KeyPair TEST_KEY_PAIR = generateRsaKeyPair();

	@TestConfiguration
	static class TestJwtConfig {
		@Bean
		JwtDecoder jwtDecoder() {
			return NimbusJwtDecoder.withPublicKey((RSAPublicKey) TEST_KEY_PAIR.getPublic()).build();
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RabbitTemplate rabbitTemplate;

	@Test
	void meReturnsAuthenticatedUserRoleAndDemoModeFalse() throws Exception {
		mockMvc.perform(get("/api/issues/me").with(student(1)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(1))
				.andExpect(jsonPath("$.role").value("STUDENT"))
				.andExpect(jsonPath("$.isAdmin").value(false))
				.andExpect(jsonPath("$.demoMode").value(false));

		mockMvc.perform(get("/api/issues/me").with(admin(2)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(2))
				.andExpect(jsonPath("$.role").value("ADMIN"))
				.andExpect(jsonPath("$.isAdmin").value(true));
	}

	@Test
	void studentCreatesListsAndCannotSeeAnotherStudentsReport() throws Exception {
		mockMvc.perform(post("/api/issues")
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"spaceId":3,"title":"Broken lamp","description":"Lamp in room 2 is out","type":"ELECTRICITY"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("SUBMITTED"))
				.andExpect(jsonPath("$.userId").value(1))
				.andExpect(jsonPath("$.spaceId").value(3));

		mockMvc.perform(get("/api/issues").with(student(1)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].title").value("Broken lamp"));

		mockMvc.perform(get("/api/issues").with(student(2)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isEmpty());
	}

	@Test
	void missingTokenAndDemoHeaderRejectedWhenDemoModeDisabled() throws Exception {
		mockMvc.perform(get("/api/issues"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/issues").header("X-Student-Id", "1"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void invalidBearerTokenIsRejectedEvenWithStudentHeader() throws Exception {
		mockMvc.perform(get("/api/issues")
						.header("Authorization", "Bearer invalid.jwt.token")
						.header("X-Student-Id", "2"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void invalidBodyIsRejected() throws Exception {
		mockMvc.perform(post("/api/issues")
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void otherStudentCannotOpenUpdateOrDeleteReport() throws Exception {
		String id = createIssue(1, "Mine");

		mockMvc.perform(get("/api/issues/" + id).with(student(2)))
				.andExpect(status().isNotFound());

		mockMvc.perform(put("/api/issues/" + id)
						.with(student(2))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Hijacked"}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(delete("/api/issues/" + id).with(student(2)))
				.andExpect(status().isNotFound());
	}

	@Test
	void statusChangeRequiresNonBlankNoteAndFollowsTransitions() throws Exception {
		String id = createIssue(1, "Projector");

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.with(admin(2))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"IN_PROGRESS","note":"   "}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.with(admin(2))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"RESOLVED","note":"Bulb replaced"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESOLVED"));

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.with(admin(2))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"REJECTED","note":"Too late"}
								"""))
				.andExpect(status().isConflict());
	}

	@Test
	void authorCanUpdateAndDeleteOnlyWhileSubmitted() throws Exception {
		String id = createIssue(1, "Door");

		mockMvc.perform(put("/api/issues/" + id)
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Door stuck","type":"EQUIPMENT"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Door stuck"))
				.andExpect(jsonPath("$.type").value("EQUIPMENT"));

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"IN_PROGRESS","note":"I am not an admin"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.with(admin(9))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"IN_PROGRESS","note":"Technician assigned"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.history[0].oldStatus").value("SUBMITTED"))
				.andExpect(jsonPath("$.history[0].newStatus").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.history[0].changedBy").value(9))
				.andExpect(jsonPath("$.history[0].note").value("Technician assigned"));

		mockMvc.perform(put("/api/issues/" + id)
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"title":"Too late"}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(delete("/api/issues/" + id).with(student(1)))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/issues/" + id + "/history").with(student(1)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].newStatus").value("IN_PROGRESS"));
	}

	@Test
	void adminFiltersByTypeSpaceAndSearchQuery() throws Exception {
		createIssue(1, "Lamp");
		mockMvc.perform(post("/api/issues")
						.with(student(2))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"spaceId":8,"title":"No wifi","description":"Library wifi is down","type":"INTERNET"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/issues")
						.with(admin(9))
						.param("type", "INTERNET")
						.param("spaceId", "8")
						.param("q", "LIBRARY"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].title").value("No wifi"));

		mockMvc.perform(get("/api/issues")
						.with(admin(9))
						.param("sort", "title,asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].title").value("Lamp"));
	}

	@Test
	void commentsAndPhotosFollowTheAuthorRules() throws Exception {
		String id = createIssue(1, "Window");

		mockMvc.perform(post("/api/issues/" + id + "/comments")
						.with(student(2))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"content":"Not my report"}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(post("/api/issues/" + id + "/comments")
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"content":"Still broken"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.authorId").value(1))
				.andExpect(jsonPath("$.content").value("Still broken"));

		mockMvc.perform(post("/api/issues/" + id + "/photos")
						.with(student(1))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"imageUrl":"https://cdn.campus.example/window.jpg"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.imageUrl").value("https://cdn.campus.example/window.jpg"));

		MockMultipartFile file = new MockMultipartFile(
				"file", "room.png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47});
		mockMvc.perform(multipart("/api/issues/" + id + "/photos").file(file).with(student(1)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.imageUrl").exists());
	}

	@Test
	void signedMs1TokenWithRoleClaimIsAccepted() throws Exception {
		String id = createIssue(1, "Socket");
		String token = signedToken("2", "ADMIN");
		mockMvc.perform(patch("/api/issues/" + id + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"REJECTED","note":"Duplicate report"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED"));
	}

	private String createIssue(long userId, String title) throws Exception {
		String body = mockMvc.perform(post("/api/issues")
						.with(student(userId))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"spaceId":3,"title":"%s","description":"Needs a look","type":"OTHER"}
								""".formatted(title)))
				.andExpect(status().isCreated())
				.andReturn()
				.getResponse()
				.getContentAsString();
		int marker = body.indexOf("\"id\":");
		int start = marker + 5;
		int end = start;
		while (end < body.length() && Character.isDigit(body.charAt(end))) {
			end++;
		}
		return body.substring(start, end);
	}

	private static org.springframework.test.web.servlet.request.RequestPostProcessor student(long id) {
		return jwt().jwt(token -> token.subject(Long.toString(id)))
				.authorities(new SimpleGrantedAuthority("ROLE_STUDENT"));
	}

	private static org.springframework.test.web.servlet.request.RequestPostProcessor admin(long id) {
		return jwt().jwt(token -> token.subject(Long.toString(id)))
				.authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
	}

	private static String signedToken(String subject, String role) throws Exception {
		RSAPrivateKey key = (RSAPrivateKey) TEST_KEY_PAIR.getPrivate();
		Date now = new Date();
		JWTClaimsSet claims = new JWTClaimsSet.Builder()
				.subject(subject)
				.claim("role", role)
				.issueTime(now)
				.expirationTime(new Date(now.getTime() + 3_600_000))
				.build();
		SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
		jwt.sign(new RSASSASigner(key));
		return jwt.serialize();
	}

	private static KeyPair generateRsaKeyPair() {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("RSA algorithm not available", ex);
		}
	}
}
