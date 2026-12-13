package com.campusfind.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}

	@Bean
	public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
		return builder.routes()

				// Route statique vers Lost & Found - Annonces
				.route("lost-found-annonces", r -> r
						.path("/api/annonces/**")
						.uri("lb://lost-found-service"))

				// Route statique vers Lost & Found - Messages
				.route("lost-found-messages", r -> r
						.path("/api/messages/**")
						.uri("lb://lost-found-service"))

				.build();
	}
}
