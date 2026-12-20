package com.campusfind.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import com.campusfind.gatewayloadbalancer.RoomReservationRandomLoadBalancerConfig;

@SpringBootApplication
@LoadBalancerClient(
		name = "room-reservation-service",
		configuration = RoomReservationRandomLoadBalancerConfig.class
)
public class ApiGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatewayApplication.class, args);
	}

}
