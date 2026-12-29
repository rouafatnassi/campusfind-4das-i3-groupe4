package tn.campusfind.campusissues.config;

import org.springframework.beans.factory.annotation.Value;
import tn.campusfind.campusissues.security.UserIdResolver;
import tn.campusfind.campusissues.security.DemoStudentAuthFilter;
import tn.campusfind.campusissues.security.JwtRoleConverter;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProperties securityProperties,
			@Value("${app.user-service.url:http://localhost:8081}") String userServiceUrl) throws Exception {
		UserIdResolver userIds = new UserIdResolver(userServiceUrl);
		if (securityProperties.demoMode()) {
			log.warn("DEMO AUTH MODE IS ENABLED (app.security.demo-mode=true). "
					+ "Requests without Authorization header may authenticate via X-Student-Id. "
					+ "Admin IDs: {}. Do NOT enable this in production.",
					securityProperties.demoAdminIds());
		}

		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(cors -> cors.configurationSource(corsConfigurationSource()))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(
								"/actuator/health",
								"/actuator/health/**",
								"/actuator/info",
								"/v3/api-docs",
								"/v3/api-docs/**",
								"/swagger-ui.html",
								"/swagger-ui/**"
						).permitAll()
						.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
						.requestMatchers("/api/issues/**").hasAnyRole("STUDENT", "ADMIN")
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.jwtAuthenticationConverter(new JwtRoleConverter(userIds::resolve)))
						.authenticationEntryPoint((request, response, ex) ->
								write(response, 401, "Authentication required"))
						.accessDeniedHandler((request, response, ex) ->
								write(response, 403, "Access denied")))
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((request, response, authEx) ->
								write(response, 401, "Authentication required"))
						.accessDeniedHandler((request, response, denied) ->
								write(response, 403, "Access denied")));

		if (securityProperties.demoMode()) {
			http.addFilterBefore(new DemoStudentAuthFilter(securityProperties), BearerTokenAuthenticationFilter.class);
		}

		return http.build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOriginPatterns(List.of("*"));
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("*"));
		config.setExposedHeaders(List.of("Location"));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

	private void write(HttpServletResponse response, int status, String message) throws java.io.IOException {
		response.setStatus(status);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType("application/json");
		response.getWriter().write("{\"status\":" + status + ",\"message\":\"" + message + "\"}");
	}
}
