package tn.esprit.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

@SpringBootTest(properties = "eureka.client.enabled=false")
class ApiGatewayApplicationTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void routesUserApiToEurekaService() {
        Route route = routeLocator.getRoutes()
                .filter(candidate -> candidate.getId().equals("user-management-service"))
                .blockFirst();

        assertNotNull(route);
        assertEquals(URI.create("lb://USER-MANAGEMENT-SERVICE"), route.getUri());
        assertTrue(Mono.from(route.getPredicate().apply(MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users").build()))).block());
        assertTrue(Mono.from(route.getPredicate().apply(MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users/42").build()))).block());
    }
}
