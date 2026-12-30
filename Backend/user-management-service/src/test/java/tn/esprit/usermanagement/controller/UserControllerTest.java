package tn.esprit.usermanagement.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.usermanagement.config.SecurityConfig;
import tn.esprit.usermanagement.domain.Role;
import tn.esprit.usermanagement.domain.UserStatus;
import tn.esprit.usermanagement.service.UserService;
import tn.esprit.usermanagement.web.UserProfileResponse;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Test
    void allUserManagementRoutesRequireAdmin() throws Exception {
        when(userService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void expressionServiceCanOnlyVerifyUserExistence() throws Exception {
        when(userService.findById(1L)).thenReturn(null);

        mockMvc.perform(get("/api/users/internal/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_EXPRESSION_SERVICE"))))
                .andExpect(status().isNoContent());
        verify(userService).findById(1L);

        mockMvc.perform(get("/api/users/internal/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCanReadOwnProfile() throws Exception {
        when(userService.findOwnProfile(any(Jwt.class), eq(Role.STUDENT))).thenReturn(
                new UserProfileResponse(1L, "Ahmed", "Khadraoui", "eudiant",
                        "student@example.com", null, null, LocalDateTime.now(), LocalDateTime.now()));

        mockMvc.perform(get("/api/users/me")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STUDENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pseudo").value("eudiant"));
    }

    @Test
    void keycloakRealmRolesAreMappedToSpringAuthorities() {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("realm_access", Map.of("roles", List.of("STUDENT", "ADMIN")))
                .build();

        var authentication = jwtAuthenticationConverter.convert(token);

        org.junit.jupiter.api.Assertions.assertNotNull(authentication);
        org.junit.jupiter.api.Assertions.assertTrue(
                authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN")));
        org.junit.jupiter.api.Assertions.assertTrue(
                authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_STUDENT")));
    }

    @Test
    void expressionServiceRealmRoleIsMappedToSpringAuthority() {
        Jwt token = Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .claim("realm_access", Map.of("roles", List.of("EXPRESSION_SERVICE")))
                .build();

        var authentication = jwtAuthenticationConverter.convert(token);

        org.junit.jupiter.api.Assertions.assertNotNull(authentication);
        org.junit.jupiter.api.Assertions.assertTrue(
                authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_EXPRESSION_SERVICE")));
    }
}
