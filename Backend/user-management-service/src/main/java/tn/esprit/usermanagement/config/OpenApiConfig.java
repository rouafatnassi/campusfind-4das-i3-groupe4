package tn.esprit.usermanagement.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger de MS1. Le serveur "/" fait passer "Try it out" par l'hote courant
 * (l'API Gateway sur http://localhost:8090), et le bouton Authorize ajoute le jeton Keycloak.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "CampusFind - User Management API (MS1)",
                version = "1.0",
                description = "Profils des utilisateurs. /api/users/me : STUDENT ou ADMIN ; le reste : ADMIN."),
        servers = @Server(url = "/", description = "Hote courant (API Gateway ou service)"),
        security = @SecurityRequirement(name = "bearer-jwt"))
@SecurityScheme(
        name = "bearer-jwt",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Jeton d'acces Keycloak (realm user-management)")
public class OpenApiConfig {
}
