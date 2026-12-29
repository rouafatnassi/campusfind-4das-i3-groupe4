package tn.esprit.usermanagement.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.usermanagement.config.SecurityConfig;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.UserStatus;
import tn.esprit.usermanagement.service.UserService;
import tn.esprit.usermanagement.web.CreateUserRequest;
import tn.esprit.usermanagement.web.UserResponse;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Test
    void createReturnsUserWithoutPasswordHashForAdminToken() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        when(userService.create(any(CreateUserRequest.class))).thenReturn(
                new UserResponse(1L, "Amira", "Ben Ali", "amira", "amira@example.com",
                        null, null, Role.STUDENT, UserStatus.ACTIVE, now, now)
        );

        mockMvc.perform(post("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType("application/json")
                        .content("""
                                {
                                  "firstName": "Amira",
                                  "lastName": "Ben Ali",
                                  "pseudo": "amira",
                                  "email": "amira@example.com",
                                  "password": "unMotDePasseSolide",
                                  "role": "STUDENT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void createRejectsInvalidEmailForAdminToken() throws Exception {
        mockMvc.perform(post("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType("application/json")
                        .content("""
                                {
                                  "firstName": "Amira",
                                  "lastName": "Ben Ali",
                                  "pseudo": "amira",
                                  "email": "pas-un-email",
                                  "password": "unMotDePasseSolide",
                                  "role": "STUDENT"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void userCollectionRoutesRequireAdmin() throws Exception {
        when(userService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void currentProfileIsAvailableToStudentsAndUsesKeycloakIdentity() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        when(userService.currentProfile(any(Jwt.class))).thenReturn(
                new UserResponse(7L, "Etudiant", "Test", "campusfind.etudiant.test",
                        "student@example.com", null, null, Role.STUDENT, UserStatus.ACTIVE, now, now)
        );

        mockMvc.perform(get("/api/users/me")
                        .with(jwt()
                                .jwt(token -> token.subject("keycloak-sub")
                                        .claim("email", "student@example.com")
                                        .claim("preferred_username", "campusfind.etudiant.test"))
                                .authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void currentProfileUpdateIsAvailableToStudents() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        when(userService.updateCurrentProfile(any(Jwt.class), any())).thenReturn(
                new UserResponse(7L, "Etudiant", "Test", "nouveau-pseudo",
                        "student@example.com", null, null, Role.STUDENT, UserStatus.ACTIVE, now, now)
        );

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT")))
                        .contentType("application/json")
                        .content("""
                                {
                                  "firstName": "Etudiant",
                                  "lastName": "Test",
                                  "pseudo": "nouveau-pseudo",
                                  "profilePicture": null,
                                  "bio": "Profil étudiant"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pseudo").value("nouveau-pseudo"));
    }

    @Test
    void expressionServiceCanOnlyVerifyUsersThroughInternalRoute() throws Exception {
        when(userService.findById(42L)).thenReturn(
                new UserResponse(42L, "Amira", "Ben Ali", "amira", "amira@example.com",
                        null, null, Role.STUDENT, UserStatus.ACTIVE, LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(get("/api/users/internal/42")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EXPRESSION_SERVICE"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/42")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EXPRESSION_SERVICE"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void keycloakRealmRolesAreMappedToSpringAuthorities() {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("realm_access", Map.of("roles", List.of("STUDENT", "ADMIN", "EXPRESSION_SERVICE")))
                .build();

        var authentication = jwtAuthenticationConverter.convert(token);

        org.junit.jupiter.api.Assertions.assertNotNull(authentication);
        org.junit.jupiter.api.Assertions.assertTrue(
                authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
        org.junit.jupiter.api.Assertions.assertTrue(
                authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_STUDENT")));
        org.junit.jupiter.api.Assertions.assertTrue(
                authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_EXPRESSION_SERVICE")));
    }
}
