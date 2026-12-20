package com.campusfind.roomreservationservice.security;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;

/**
 * Obtient un access token Keycloak via le flux client_credentials
 * (compte de service "room-reservation-client") pour appeler user-management-service.
 * Le token est mis en cache jusqu'à peu avant son expiration.
 */
@Service
public class KeycloakTokenService {

    private static final long EXPIRY_MARGIN_SECONDS = 30;

    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private final RestClient restClient;

    private String cachedToken;
    private Instant cachedTokenExpiresAt = Instant.EPOCH;

    public KeycloakTokenService(
            @Value("${keycloak.token-uri}") String tokenUri,
            @Value("${keycloak.client-id}") String clientId,
            @Value("${keycloak.client-secret}") String clientSecret
    ) {
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.restClient = RestClient.create();
    }

    public synchronized String getAccessToken() {
        if (cachedToken != null && Instant.now().isBefore(cachedTokenExpiresAt)) {
            return cachedToken;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        TokenResponse response;
        try {
            response = restClient.post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
        } catch (RestClientException exception) {
            throw new KeycloakUnavailableException("Impossible de récupérer le token Keycloak", exception);
        }

        if (response == null || response.accessToken() == null) {
            throw new KeycloakUnavailableException("Impossible de récupérer le token Keycloak");
        }

        cachedToken = response.accessToken();
        long lifetime = Math.max(0, response.expiresIn() - EXPIRY_MARGIN_SECONDS);
        cachedTokenExpiresAt = Instant.now().plusSeconds(lifetime);
        return cachedToken;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn
    ) {
    }
}
