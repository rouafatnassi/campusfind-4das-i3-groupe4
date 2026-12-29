package study_community_service;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * MS5 - Study Community Service.
 *
 * @EnableDiscoveryClient : le service s'enregistre dans Eureka (atelier Eureka).
 * @EnableFeignClients    : active les interfaces @FeignClient du package client (atelier 3).
 * @OpenAPIDefinition     : Swagger utilisable depuis la Gateway (serveur "/") avec le jeton Keycloak (bouton Authorize).
 */
@OpenAPIDefinition(
		servers = @Server(url = "/", description = "Hote courant (API Gateway :8090 ou service :8085)"),
		info = @Info(
				title = "CampusFind - Study Community API (MS5)",
				version = "1.0",
				description = "Matieres, groupes d'etude, adhesions, messages, seances de revision et participations."),
		security = @SecurityRequirement(name = "bearer-jwt"))
@SecurityScheme(
		name = "bearer-jwt",
		type = SecuritySchemeType.HTTP,
		scheme = "bearer",
		bearerFormat = "JWT",
		description = "Jeton d'acces Keycloak (realm user-management), verifie par l'API Gateway")
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class StudyCommunityServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudyCommunityServiceApplication.class, args);
	}

}
