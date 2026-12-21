package com.campusfind.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import com.campusfind.gatewayloadbalancer.RoomReservationRandomLoadBalancerConfig;

/**
 * API Gateway CampusFind : point d'entree unique (port 8090).
 *
 * Les routes sont declarees UNE seule fois, dans les fichiers de configuration :
 *  - application-eureka.properties (profil par defaut) : "lb://nom-du-service",
 *    la Gateway demande a Eureka l'adresse d'une instance (atelier API Gateway, Partie 3) ;
 *  - application-static.properties : URL fixes, sans Eureka (Partie 2).
 *
 * Load balancing : Round Robin par defaut, Random pour room-reservation-service
 * (RoomReservationRandomLoadBalancerConfig, volontairement hors du package scanne).
 */
@SpringBootApplication
@EnableDiscoveryClient
@LoadBalancerClient(
		name = "room-reservation-service",
		configuration = RoomReservationRandomLoadBalancerConfig.class
)
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}
}
