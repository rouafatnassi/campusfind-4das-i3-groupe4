package com.campusfind.roomreservationservice.security;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;

/**
 * Configuration Feign dédiée au client user-management : ajoute
 * "Authorization: Bearer <token>" à chaque appel.
 *
 * Volontairement SANS @Configuration : elle n'est référencée que via
 * {@code @FeignClient(configuration = KeycloakFeignConfig.class)} et ne
 * s'applique donc pas à d'autres clients Feign.
 */
public class KeycloakFeignConfig {

    @Bean
    public RequestInterceptor keycloakRequestInterceptor(KeycloakTokenService keycloakTokenService) {
        return requestTemplate -> requestTemplate.header(
                "Authorization",
                "Bearer " + keycloakTokenService.getAccessToken()
        );
    }
}
