package tn.esprit.usermanagement.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import tn.esprit.usermanagement.domain.Role;

@Configuration
public class SecurityConfig {

    private final String clientId;

    public SecurityConfig(@Value("${app.keycloak.client-id:user-management-client}") String clientId) {
        this.clientId = clientId;
    }

    @Bean
    @Order(1)
    SecurityFilterChain internalUserSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/internal/users/**")
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/internal/users/*").permitAll()
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::extractAuthorities);
        return converter;
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Set<String> roleNames = new LinkedHashSet<>();
        addRoles(jwt.getClaim("realm_access"), roleNames);
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null) {
            addRoles(resourceAccess.get(clientId), roleNames);
        }
        List<GrantedAuthority> authorities = new ArrayList<>();
        roleNames.stream()
                .filter(role -> role.equals(Role.ADMIN.name()) || role.equals(Role.STUDENT.name()))
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .forEach(authorities::add);
        return authorities;
    }

    private void addRoles(Object claim, Set<String> roleNames) {
        if (!(claim instanceof Map<?, ?> roleContainer)) {
            return;
        }
        Object roles = roleContainer.get("roles");
        if (roles instanceof List<?> roleList) {
            roleList.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .forEach(roleNames::add);
        }
    }
}
