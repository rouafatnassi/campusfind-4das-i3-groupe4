package com.campusfind.api_gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ApiGatewayApplicationTests {

	@Autowired
	private RouteLocator routeLocator;

	@Test
	void contextLoads() {
	}

	@Test
	void routesExpressionEndpointsThroughEureka() {
		Map<String, Route> routes = routeLocator.getRoutes()
				.collectList()
				.block()
				.stream()
				.collect(Collectors.toMap(Route::getId, route -> route));

		assertTrue(routes.containsKey("study-community-route"));
		assertTrue(routes.containsKey("expression-publications-route"));
		assertTrue(routes.containsKey("expression-reports-route"));
		assertEquals("lb://expression-service",
				routes.get("expression-publications-route").getUri().toString());
		assertEquals("lb://expression-service",
				routes.get("expression-reports-route").getUri().toString());
		assertTrue(Boolean.TRUE.equals(Mono.from(routes.get("expression-publications-route").getPredicate().apply(
				MockServerWebExchange.from(MockServerHttpRequest.get("/api/publications").build()))).block()));
		assertTrue(Boolean.TRUE.equals(Mono.from(routes.get("expression-publications-route").getPredicate().apply(
				MockServerWebExchange.from(MockServerHttpRequest.get("/api/publications/1/commentaires").build()))).block()));
		assertTrue(Boolean.TRUE.equals(Mono.from(routes.get("expression-reports-route").getPredicate().apply(
				MockServerWebExchange.from(MockServerHttpRequest.get("/api/signalements").build()))).block()));
	}

}
