package tn.campusfind.campusissues.security;

import tn.campusfind.campusissues.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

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
		if (JwtRoleConverter.PROFILE_UNAVAILABLE.equals(authentication.getName())) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "User Management is unavailable");
		}
		if (authentication.getName() != null && !authentication.getName().isBlank()) {
			return authentication.getName();
		}
		throw new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user subject is missing");
	}
}
