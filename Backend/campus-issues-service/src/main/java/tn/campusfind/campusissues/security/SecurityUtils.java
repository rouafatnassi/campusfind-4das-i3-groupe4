package tn.campusfind.campusissues.security;

import tn.campusfind.campusissues.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class SecurityUtils {

	private SecurityUtils() {
	}

	public static Long requireUserId() {
		String subject = subject();
		try {
			return Long.valueOf(subject);
		} catch (NumberFormatException ex) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "User identifier must be a numeric user id");
		}
	}

	public static boolean isAdmin() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null) {
			return false;
		}
		return authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.anyMatch("ROLE_ADMIN"::equals);
	}

	private static String subject() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
		}
		if (authentication.getPrincipal() instanceof Jwt jwt && jwt.getSubject() != null) {
			return jwt.getSubject();
		}
		if (authentication instanceof JwtAuthenticationToken token && token.getToken().getSubject() != null) {
			return token.getToken().getSubject();
		}
		if (authentication.getPrincipal() instanceof String principal && !principal.isBlank()) {
			return principal;
		}
		throw new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user subject is missing");
	}
}
