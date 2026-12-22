package tn.campusfind.campusissues.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtRoleConverterTest {

	private final JwtRoleConverter converter = new JwtRoleConverter();

	@Test
	void extractsSingleRoleClaim() {
		Jwt jwt = Jwt.withTokenValue("tok")
				.header("alg", "RS256")
				.subject("42")
				.claim("role", "STUDENT")
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(60))
				.build();

		AbstractAuthenticationToken auth = converter.convert(jwt);
		assertEquals("42", auth.getName());
		assertEquals(Set.of("ROLE_STUDENT"), authorities(auth));
	}

	@Test
	void extractsRolesListAndPreservesExistingRolePrefix() {
		Jwt jwt = Jwt.withTokenValue("tok")
				.header("alg", "RS256")
				.subject("7")
				.claim("roles", List.of("ROLE_ADMIN", "STUDENT"))
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(60))
				.build();

		AbstractAuthenticationToken auth = converter.convert(jwt);
		assertEquals(Set.of("ROLE_ADMIN", "ROLE_STUDENT"), authorities(auth));
	}

	private Set<String> authorities(AbstractAuthenticationToken auth) {
		return auth.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.collect(Collectors.toSet());
	}
}
