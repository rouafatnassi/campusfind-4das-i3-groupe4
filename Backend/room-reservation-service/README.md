# Room Reservation Service API

## Swagger UI

Start the service and open [Swagger UI](http://localhost:8082/swagger-ui/index.html). Use **Try it out** to send requests to the endpoints. The OpenAPI document is available at [http://localhost:8082/v3/api-docs](http://localhost:8082/v3/api-docs).

Swagger is also available through the API Gateway at [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html), with the OpenAPI document at [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs). The Gateway must be running and registered with Eureka along with this service.

## Actuator

The service exposes `health`, `info`, `metrics`, and `loggers` under `/actuator` without authentication. Health details remain hidden; the health response reports the overall status only. The reservation API and Swagger routes remain unchanged. Because these Actuator endpoints are public (including metrics and logger controls), restrict access to the service to trusted networks outside local development.

Examples:

```powershell
curl.exe http://localhost:8082/actuator/health
curl.exe http://localhost:8082/actuator/info
curl.exe http://localhost:8082/actuator/metrics
```

Health details include the built-in database check and a custom reservation-store check. Eureka is configured to use the service health indicator and advertises `/actuator/health` and `/actuator/info` as its health and status URLs.

## Endpoints

| Resource | Operations |
| --- | --- |
| Reservations | `GET/POST /api/reservations`, `GET/PUT/DELETE /api/reservations/{id}`, `GET /api/reservations/by-student?studentId=...`, `POST /api/reservations/{id}/cancel?studentId=...` |
| Study spaces | `GET/POST /api/study-spaces`, `GET/PUT/DELETE /api/study-spaces/{id}` |
| Equipment | `GET/POST /api/equipments`, `GET/PUT/DELETE /api/equipments/{id}` |

The API resources are also available through the Gateway on port `8080`.

## Architecture communications

The service is registered in Eureka as `room-reservation-service`. The existing API Gateway route forwards `/api/reservations/**` to this service. Study Community also exposes `POST /api/community/reservations`; it calls this service through OpenFeign using the Eureka service name, with no host or port hard-coded.

Before creating or updating a reservation, Room Reservation calls `GET /internal/users/{studentId}` on the Eureka service `user-management-service`. The provider must return a JSON object for an existing user and `404 Not Found` for an unknown user. A missing provider maps to `503 Service Unavailable`; unreadable provider JSON maps to `502 Bad Gateway`.

Confirmed and cancelled reservations are published as JSON events to the durable topic exchange `reservation.events` with routing keys `reservation.confirmed` and `reservation.cancelled`. Room Reservation declares the durable `notifications.queue` used by the notification service. User Management independently binds `user-management.reservation-events.queue` to the same exchange, so it receives its own copy and does not compete with the notification consumer. Start RabbitMQ before creating or cancelling reservations:

```powershell
docker compose -f ..\workshop-rabbitmq.yml up -d
```

RabbitMQ connection settings can be overridden with `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, and `RABBITMQ_PASSWORD`.

The service listens on port `8082` by default, as shown in the architecture diagram; User Management uses `8081`. Override Room Reservation's port with `SERVER_PORT` if needed.
