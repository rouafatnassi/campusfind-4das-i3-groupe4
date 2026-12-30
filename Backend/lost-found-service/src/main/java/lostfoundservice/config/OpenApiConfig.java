package lostfoundservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger de MS3. Le serveur "/" fait passer "Try it out" par l'hote courant
 * (l'API Gateway sur http://localhost:8090) au lieu de l'adresse interne du conteneur,
 * et le bouton Authorize ajoute le jeton Keycloak demande par la Gateway.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "CampusFind - Lost & Found API (MS3)",
                version = "1.0",
                description = "Annonces d'objets perdus et trouves, photos et messages."),
        servers = @Server(url = "/", description = "Hote courant (API Gateway ou service)"),
        security = @SecurityRequirement(name = "bearer-jwt"))
@SecurityScheme(
        name = "bearer-jwt",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Jeton d'acces Keycloak (realm user-management), verifie par l'API Gateway")
public class OpenApiConfig {
}
