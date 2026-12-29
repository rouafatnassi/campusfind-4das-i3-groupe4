package tn.campusfind.campusissues.security;

import java.util.Map;
import java.util.function.Function;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads the role issued by MS1. Accepts a string claim {@code role},
 * a list claim {@code roles}, or {@code authorities}.
 */
public class JwtRoleConverter implements Converter<Jwt, AbstractAuthenticationToken> {

	/** Valeur utilisée quand User Management ne répond pas. */
	static final String PROFILE_UNAVAILABLE = "profile-unavailable";

	private final Function<Jwt, String> userId;

	public JwtRoleConverter() {
		this(Jwt::getSubject);
	}

	public JwtRoleConverter(Function<Jwt, String> userId) {
		this.userId = userId;
	}

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		Collection<GrantedAuthority> authorities = extract(jwt);
		String subject = jwt.getSubject();
		if (subject == null || subject.matches("\\d+")) {
			return new JwtAuthenticationToken(jwt, authorities, subject);
		}
		try {
			return new JwtAuthenticationToken(jwt, authorities, userId.apply(jwt));
		} catch (HttpClientErrorException.Forbidden ex) {
			// compte suspendu ou désactivé dans User Management : aucun rôle, donc 403
			return new JwtAuthenticationToken(jwt, List.of(), subject);
		} catch (RestClientException | IllegalStateException ex) {
			return new JwtAuthenticationToken(jwt, authorities, PROFILE_UNAVAILABLE);
		}
	}

	private Collection<GrantedAuthority> extract(Jwt jwt) {
		Set<String> roles = new LinkedHashSet<>();
		// Keycloak : realm_access.roles
		Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
		if (realmAccess != null) {
			collect(roles, realmAccess.get("roles"));
		}
		collect(roles, jwt.getClaim("role"));
		collect(roles, jwt.getClaim("roles"));
		collect(roles, jwt.getClaim("authorities"));
		List<GrantedAuthority> authorities = new ArrayList<>();
		for (String role : roles) {
			String normalized = role.startsWith("ROLE_") ? role : "ROLE_" + role;
			authorities.add(new SimpleGrantedAuthority(normalized));
		}
		return authorities;
	}

	private void collect(Set<String> roles, Object claim) {
		if (claim instanceof String value) {
			for (String part : value.split("[,\\s]+")) {
				if (!part.isBlank()) {
					roles.add(part.trim());
				}
			}
		} else if (claim instanceof Collection<?> values) {
			for (Object value : values) {
				collect(roles, value);
			}
		}
	}
}
