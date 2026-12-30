package tn.campusfind.campusissues.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
		info = @Info(
				title = "FreeSpace - MS6 Campus Issues API",
				version = "1.0.0",
				description = "Campus problem reports, photos, comments, status workflow and audit history"
		),
		// "/" : "Try it out" passe par l'hote courant (API Gateway), pas par l'adresse interne
		servers = @Server(url = "/", description = "Hote courant (API Gateway ou service)"),
		security = @SecurityRequirement(name = "bearer-jwt")
)
@SecurityScheme(
		name = "bearer-jwt",
		type = SecuritySchemeType.HTTP,
		scheme = "bearer",
		bearerFormat = "JWT"
)
public class OpenApiConfig {
}
