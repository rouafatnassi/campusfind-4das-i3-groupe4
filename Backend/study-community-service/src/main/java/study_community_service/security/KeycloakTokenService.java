package study_community_service.security;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import study_community_service.api.ApiException;

import java.time.Instant;

/**
 * Jeton Keycloak "client_credentials" pour appeler User Management
 * (meme principe que Room Reservation et Lost & Found).
 * Le jeton est garde en cache jusqu'a peu avant son expiration.
 */
@Service
public class KeycloakTokenService {

    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final RestClient restClient = RestClient.create();

    private String jeton;
    private Instant expireLe = Instant.EPOCH;

    public KeycloakTokenService(@Value("${keycloak.token-uri}") String tokenUri,
                                @Value("${keycloak.client-id}") String clientId,
                                @Value("${keycloak.client-secret:}") String clientSecret) {
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String jeton() {
        if (jeton != null && Instant.now().isBefore(expireLe)) {
            return jeton;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        try {
            Reponse r = restClient.post().uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form).retrieve().body(Reponse.class);
            if (r == null || r.accessToken() == null) {
                throw new IllegalStateException("reponse vide");
            }
            jeton = r.accessToken();
            expireLe = Instant.now().plusSeconds(Math.max(0, r.expiresIn() - 30));
            return jeton;
        } catch (RestClientException | IllegalStateException e) {
            throw new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "Keycloak indisponible : impossible d'appeler User Management.");
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Reponse(@JsonProperty("access_token") String accessToken, @JsonProperty("expires_in") long expiresIn) {
    }
}
