
package lostfoundservice.security;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KeycloakFeignConfig {

    private final KeycloakTokenService keycloakTokenService;

    public KeycloakFeignConfig(
            KeycloakTokenService keycloakTokenService) {
        this.keycloakTokenService = keycloakTokenService;
    }

    @Bean
    public RequestInterceptor keycloakRequestInterceptor() {
        return requestTemplate -> {
            String token = keycloakTokenService.getAccessToken();

            requestTemplate.header(
                    "Authorization",
                    "Bearer " + token
            );
        };
    }
}
