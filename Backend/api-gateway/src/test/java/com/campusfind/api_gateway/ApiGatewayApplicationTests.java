package com.campusfind.api_gateway;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.RoundRobinLoadBalancer;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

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
						"lost-found-route", "user-management-route", "notification-route",
						"student-expression-route");
		assertThat(routes).extracting(Route::getId).doesNotHaveDuplicates();
		assertThat(uriDe(routes, "notification-route")).isEqualTo("lb://notification-service");
		assertThat(uriDe(routes, "lost-found-route")).isEqualTo("lb://lost-found-service");
		assertThat(uriDe(routes, "room-reservation-route")).isEqualTo("lb://room-reservation-service");
		assertThat(uriDe(routes, "student-expression-route")).isEqualTo("lb://expression-service");
		assertThat(loadBalancerClientFactory.getInstance("room-reservation-service"))
				.isInstanceOf(RandomLoadBalancer.class);
		assertThat(loadBalancerClientFactory.getInstance("study-community-service"))
				.isInstanceOf(RoundRobinLoadBalancer.class);
	}

	@Test
	void expressionRouteMatchesPublicationsAndReports() {
		Map<String, Route> routes = routeLocator.getRoutes()
				.collectList()
				.block(Duration.ofSeconds(10))
				.stream()
				.collect(Collectors.toMap(Route::getId, route -> route));
		Route expressionRoute = routes.get("student-expression-route");

		assertThat(expressionRoute).isNotNull();
		assertThat(matches(expressionRoute, "/api/publications/1/commentaires")).isTrue();
		assertThat(matches(expressionRoute, "/api/signalements")).isTrue();
	}

	private static boolean matches(Route route, String path) {
		return Boolean.TRUE.equals(Mono.from(route.getPredicate().apply(
				MockServerWebExchange.from(MockServerHttpRequest.get(path).build()))).block());
	}

	private static String uriDe(List<Route> routes, String id) {
		return routes.stream().filter(route -> route.getId().equals(id))
				.findFirst().orElseThrow().getUri().toString();
	}
}
