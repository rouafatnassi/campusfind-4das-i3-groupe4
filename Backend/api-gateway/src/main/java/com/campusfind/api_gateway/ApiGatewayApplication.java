package com.campusfind.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

/**
 * API Gateway CampusFind : point d'entrée unique (port 8090).
 *
 * Configuration DYNAMIQUE avec Eureka (atelier API Gateway, Partie 3, Méthode 1) :
 * "lb://nom-du-service" = la Gateway demande à Eureka l'adresse d'une instance
 * du service, puis lui transfère la requête (load balancing Round Robin par défaut).
 *
 * Les noms après "lb://" doivent être EXACTEMENT les spring.application.name
 * (ou le nom Eureka pour Node.js) de chaque microservice.
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}

	@Bean
	public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
		return builder.routes()
				// MS5 : Study Community (Roua Fatnassi)
				.route("study-community", r -> r.path("/api/community/**")
						.uri("lb://study-community-service"))
				// MS1 : User Management
				.route("user-management", r -> r.path("/api/users/**")
						.uri("lb://user-management-service"))
				// MS2 : Space / Room Reservation
				.route("space-reservation", r -> r.path("/api/spaces/**", "/api/reservations/**")
						.uri("lb://room-reservation-service"))
				// MS3 : Lost & Found
				.route("lost-found", r -> r.path("/api/annonces/**")
						.uri("lb://lost-found-service"))
				// MS4 : Student Expression
				.route("student-expression", r -> r.path("/api/publications/**")
						.uri("lb://student-expression-service"))
				// MS6 : Campus Issues
				.route("campus-issues", r -> r.path("/api/issues/**")
						.uri("lb://campus-issues-service"))
				.build();
	}
}
