package tn.esprit.usermanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void firstLoginCreatesProfileFromToken() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "RS256")
                .subject("3f1c2a9e-0000-4000-8000-000000000001")
                .claim("email", "student@example.com")
                .claim("preferred_username", "eudiant")
                .build();
        when(userRepository.findByKeycloakId(jwt.getSubject())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        var profile = userService.findOwnProfile(jwt, Role.STUDENT);

        assertThat(profile.pseudo()).isEqualTo("eudiant");
        assertThat(profile.email()).isEqualTo("student@example.com");
    }
}
