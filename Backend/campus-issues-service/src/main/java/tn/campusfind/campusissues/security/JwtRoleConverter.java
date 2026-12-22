package tn.campusfind.campusissues.security;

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

	@Override
	public AbstractAuthenticationToken convert(Jwt jwt) {
		Collection<GrantedAuthority> authorities = extract(jwt);
		return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
	}

	private Collection<GrantedAuthority> extract(Jwt jwt) {
		Set<String> roles = new LinkedHashSet<>();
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
