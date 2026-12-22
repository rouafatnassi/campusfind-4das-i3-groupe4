package tn.campusfind.campusissues.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.campusfind.campusissues.config.SecurityProperties;

import java.io.IOException;
import java.util.List;

/**
 * Opt-in demo authentication filter matching the project's current X-Student-Id login flow.
 * Active ONLY when app.security.demo-mode=true AND no Authorization header is present.
 * An invalid Authorization Bearer header is never ignored and never falls back to X-Student-Id.
 */
public class DemoStudentAuthFilter extends OncePerRequestFilter {

	public static final String STUDENT_ID_HEADER = "X-Student-Id";

	private final SecurityProperties properties;

	public DemoStudentAuthFilter(SecurityProperties properties) {
		this.properties = properties;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {

		if (properties.demoMode()
				&& SecurityContextHolder.getContext().getAuthentication() == null
				&& !hasAuthorizationHeader(request)) {
			String rawId = request.getHeader(STUDENT_ID_HEADER);
			if (rawId != null && rawId.matches("\\d{1,18}")) {
				long userId = Long.parseLong(rawId);
				if (userId > 0) {
					boolean isAdmin = properties.demoAdminIds().contains(userId);
					String role = isAdmin ? "ROLE_ADMIN" : "ROLE_STUDENT";
					UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
							Long.toString(userId),
							null,
							List.of(new SimpleGrantedAuthority(role))
					);
					SecurityContextHolder.getContext().setAuthentication(auth);
				}
			}
		}

		filterChain.doFilter(request, response);
	}

	private boolean hasAuthorizationHeader(HttpServletRequest request) {
		String authHeader = request.getHeader("Authorization");
		return authHeader != null && !authHeader.isBlank();
	}
}
