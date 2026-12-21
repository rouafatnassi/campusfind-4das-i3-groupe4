package com.campusfind.api_gateway;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.RoundRobinLoadBalancer;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "eureka.client.enabled=false")
class ApiGatewayApplicationTests {

	@Autowired
	private RouteLocator routeLocator;

	@Autowired
	private LoadBalancerClientFactory loadBalancerClientFactory;

	@Test
	void contextLoads() {
	}

	@Test
	void routesToServicesThroughEurekaAndUsesRandomForRoomReservation() {
		List<Route> routes = routeLocator.getRoutes().collectList().block(Duration.ofSeconds(10));

		assertThat(routes).isNotNull();
		assertThat(routes).extracting(Route::getId)
				.contains("study-community-route", "room-reservation-route", "room-reservation-openapi-route",
						"lost-found-route", "user-management-route", "notification-route");
		// Chaque route n'est declaree qu'une seule fois (plus de doublon Java / properties)
		assertThat(routes).extracting(Route::getId).doesNotHaveDuplicates();
		assertThat(uriDe(routes, "notification-route")).isEqualTo("lb://notification-service");
		assertThat(uriDe(routes, "lost-found-route")).isEqualTo("lb://lost-found-service");
		assertThat(uriDe(routes, "room-reservation-route")).isEqualTo("lb://room-reservation-service");
		assertThat(loadBalancerClientFactory.getInstance("room-reservation-service"))
				.isInstanceOf(RandomLoadBalancer.class);
		assertThat(loadBalancerClientFactory.getInstance("study-community-service"))
				.isInstanceOf(RoundRobinLoadBalancer.class);
	}

	private static String uriDe(List<Route> routes, String id) {
		return routes.stream().filter(route -> route.getId().equals(id))
				.findFirst().orElseThrow().getUri().toString();
	}
}
