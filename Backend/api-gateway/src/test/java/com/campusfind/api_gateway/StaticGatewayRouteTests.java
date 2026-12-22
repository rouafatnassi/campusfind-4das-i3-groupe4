package com.campusfind.api_gateway;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "eureka.client.enabled=false")
@ActiveProfiles("static")
class StaticGatewayRouteTests {

	@Autowired
	private RouteLocator routeLocator;

	@Test
	void routesDirectlyToRoomReservationWhenStaticProfileIsActive() {
		List<Route> routes = routeLocator.getRoutes().collectList().block(Duration.ofSeconds(10));

		assertThat(routes).isNotNull();
		Route reservationRoute = routes.stream()
				.filter(route -> route.getId().equals("room-reservation-route"))
				.findFirst()
				.orElseThrow();
		assertThat(reservationRoute.getUri().toString()).isEqualTo("http://localhost:8082");
		assertThat(routes).extracting(Route::getId).contains("room-reservation-openapi-route");
	}
}
