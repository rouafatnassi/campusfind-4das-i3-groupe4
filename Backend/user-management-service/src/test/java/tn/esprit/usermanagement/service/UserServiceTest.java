package tn.esprit.usermanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.User;
import tn.esprit.usermanagement.domain.UserStatus;
import tn.esprit.usermanagement.repository.UserRepository;
import tn.esprit.usermanagement.web.UserResponse;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createsAnActiveProfileFromAStudentKeycloakToken() {
        Jwt token = studentToken();
        when(userRepository.findByKeycloakSubject("keycloak-subject")).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.empty());
        when(userRepository.existsByEmailIgnoreCase("student@example.com")).thenReturn(false);
        when(userRepository.existsByPseudoIgnoreCase("student.test")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("unusable-local-password-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse profile = userService.currentProfile(token);

        assertEquals("Student", profile.firstName());
        assertEquals("Test", profile.lastName());
        assertEquals("student.test", profile.pseudo());
        assertEquals("student@example.com", profile.email());
        assertEquals(Role.STUDENT, profile.role());
        assertEquals(UserStatus.ACTIVE, profile.status());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void reusesTheProfileLinkedToTheKeycloakSubject() {
        User existing = new User(
                "Student", "Test", "student.test", "student@example.com",
                "local-password-hash", null, null, Role.STUDENT, UserStatus.ACTIVE, "keycloak-subject"
        );
        when(userRepository.findByKeycloakSubject("keycloak-subject")).thenReturn(Optional.of(existing));

        UserResponse profile = userService.currentProfile(studentToken());

        assertEquals("student@example.com", profile.email());
        verify(userRepository, never()).save(any(User.class));
    }

    private Jwt studentToken() {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("keycloak-subject")
                .claim("email", "student@example.com")
                .claim("preferred_username", "student.test")
                .claim("given_name", "Student")
                .claim("family_name", "Test")
                .claim("realm_access", Map.of("roles", List.of("STUDENT")))
                .build();
    }
}
