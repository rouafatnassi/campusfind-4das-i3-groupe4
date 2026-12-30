package com.campusfind.api_gateway.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

	@Bean
	SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		var converter = new ReactiveJwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(roles(jwt)));

		return http
				.csrf(ServerHttpSecurity.CsrfSpec::disable)
				.authorizeExchange(ex -> ex
						.pathMatchers(HttpMethod.OPTIONS).permitAll()
						.pathMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()  // Prometheus lit les metriques sans jeton
						.pathMatchers("/actuator/**").hasRole("ADMIN")
						.pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
								"/v3/api-docs/**", "/*/v3/api-docs/**").permitAll()
						// les balises <img> n'envoient pas de jeton
						.pathMatchers(HttpMethod.GET, "/uploads/annonces/**").permitAll()
						.pathMatchers(HttpMethod.GET, "/api/publications/images/**").permitAll()
						.pathMatchers("/api/users/me").hasAnyRole("STUDENT", "ADMIN")
						.pathMatchers("/api/users/**").hasRole("ADMIN")
						// MS2 : tout utilisateur connecte consulte les salles, seul l'ADMIN les gere
						.pathMatchers(HttpMethod.GET, "/api/study-spaces/**", "/api/equipments/**").authenticated()
						.pathMatchers("/api/study-spaces/**", "/api/equipments/**").hasRole("ADMIN")
						.anyExchange().authenticated())
				.oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
				.build();
	}

	/** Roles realm de Keycloak (realm_access.roles) vers ROLE_xxx. */
	private static List<GrantedAuthority> roles(Jwt jwt) {
		Map<String, Object> access = jwt.getClaimAsMap("realm_access");
		if (access == null || !(access.get("roles") instanceof Collection<?> roles)) {
			return List.of();
		}
		return roles.stream()
				.<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
				.toList();
	}
}
