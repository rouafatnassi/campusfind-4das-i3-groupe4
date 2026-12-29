package tn.campusfind.campusissues.security;

import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;

/**
 * Traduit un jeton Keycloak (sub = UUID) en ID numérique de User Management,
 * en appelant GET /api/users/me avec le jeton de l'utilisateur.
 */
public class UserIdResolver {

	private final RestClient client;

	public UserIdResolver(String userServiceUrl) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(3000);
		factory.setReadTimeout(3000);
		this.client = RestClient.builder().baseUrl(userServiceUrl).requestFactory(factory).build();
	}

	public String resolve(Jwt jwt) {
		Profile profile = client.get()
				.uri("/api/users/me")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue())
				.retrieve()
				.body(Profile.class);
		if (profile == null || profile.id() == null) {
			throw new IllegalStateException("Profil utilisateur sans id");
		}
		return profile.id().toString();
	}

	private record Profile(Long id) {
	}
}
