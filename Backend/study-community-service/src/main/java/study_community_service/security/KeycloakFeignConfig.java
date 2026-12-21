package study_community_service.security;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/**
 * Configuration Feign du client User Management : ajoute "Authorization: Bearer <jeton>".
 *
 * Volontairement SANS @Configuration : elle ne s'applique qu'au client qui la cite
 * dans @FeignClient(configuration = KeycloakFeignConfig.class).
 *
 * community.keycloak.enabled=false (tests automatiques uniquement) : aucun entete n'est ajoute.
 */
public class KeycloakFeignConfig {

    @Bean
    public RequestInterceptor keycloakRequestInterceptor(
            KeycloakTokenService tokens,
            @Value("${community.keycloak.enabled:false}") boolean actif) {
        return requete -> {
            if (actif) {
                requete.header("Authorization", "Bearer " + tokens.jeton());
            }
        };
    }
}
