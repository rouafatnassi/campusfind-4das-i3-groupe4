# API Gateway

The Gateway supports both workshop routing modes:

- **Eureka (default):** start Eureka and Room Reservation, then run the Gateway. Service routes use `lb://` discovery.
- **Static:** activate the `static` profile to route directly to Room Reservation at `http://localhost:8082`; override it with `ROOM_RESERVATION_URI` if needed.

Run either mode from `Backend`:

```powershell
.\api-gateway\mvnw.cmd -f .\api-gateway\pom.xml spring-boot:run
.\api-gateway\mvnw.cmd -f .\api-gateway\pom.xml spring-boot:run -Dspring-boot.run.profiles=static
```

The unified Swagger UI is available at `http://localhost:8080/swagger-ui.html`. It currently aggregates Room Reservation's OpenAPI document at `/room-reservation/v3/api-docs`. The Study Community service has no REST controllers or OpenAPI dependency in this repository yet, so it cannot be included as an API document.

## Random load balancing

The `eureka` profile applies Spring Cloud LoadBalancer's Random strategy only to `room-reservation-service`. To observe route and selection logs, use the DEBUG output for Spring Cloud Gateway and LoadBalancer. Run multiple Room Reservation instances to observe selections between instances.

## Postman

Import `postman/CampusFind API Gateway.postman_collection.json`. Set the collection variable `gatewayUrl` to `http://localhost:8080`, start the Gateway and Room Reservation, then run the Room Reservation requests. The collection contains Postman assertions; they are not a substitute for running the requests against the live services.

## Run tests

From `Backend`:

```powershell
.\api-gateway\mvnw.cmd -f .\api-gateway\pom.xml test
```
