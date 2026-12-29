package com.campusfind.api_gateway;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Salles et equipements (MS2) : lecture pour tous les connectes, gestion reservee a l'ADMIN. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "eureka.client.enabled=false")
class RoomSecurityTests {

	@Value("${local.server.port}")
	private int port;

	@MockitoBean
	private ReactiveJwtDecoder jwtDecoder;

	@BeforeEach
	void setUp() {
		when(jwtDecoder.decode("etudiant")).thenReturn(Mono.just(jeton("etudiant", "STUDENT")));
		when(jwtDecoder.decode("admin")).thenReturn(Mono.just(jeton("admin", "ADMIN")));
	}

	@Test
	void refuseSansJeton() {
		assertThat(appeler(HttpMethod.GET, "/api/study-spaces", null)).isEqualTo(401);
		assertThat(appeler(HttpMethod.POST, "/api/study-spaces", null)).isEqualTo(401);
	}

	@Test
	void refuseLaGestionDesSallesAUnEtudiant() {
		assertThat(appeler(HttpMethod.POST, "/api/study-spaces", "etudiant")).isEqualTo(403);
		assertThat(appeler(HttpMethod.PUT, "/api/study-spaces/1", "etudiant")).isEqualTo(403);
		assertThat(appeler(HttpMethod.DELETE, "/api/study-spaces/1", "etudiant")).isEqualTo(403);
		assertThat(appeler(HttpMethod.POST, "/api/equipments", "etudiant")).isEqualTo(403);
	}

	@Test
	void laissePasserLaConsultationLesReservationsEtLAdmin() {
		// MS2 n'est pas lance pendant le test : l'appel echoue plus loin, mais la securite l'a accepte
		assertThat(appeler(HttpMethod.GET, "/api/study-spaces", "etudiant")).isNotIn(401, 403);
		assertThat(appeler(HttpMethod.POST, "/api/reservations", "etudiant")).isNotIn(401, 403);
		assertThat(appeler(HttpMethod.POST, "/api/study-spaces", "admin")).isNotIn(401, 403);
	}

	private int appeler(HttpMethod methode, String chemin, String jeton) {
		return WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build()
				.method(methode).uri(chemin)
				.headers(headers -> {
					if (jeton != null) {
						headers.setBearerAuth(jeton);
					}
				})
				.exchange().returnResult(Void.class).getStatus().value();
	}

	private static Jwt jeton(String nom, String role) {
		return Jwt.withTokenValue(nom).header("alg", "none").subject(nom)
				.claim("realm_access", Map.of("roles", List.of(role))).build();
	}
}
