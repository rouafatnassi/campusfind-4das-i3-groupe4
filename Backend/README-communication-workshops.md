# Communication workshops: RabbitMQ and OpenFeign

These three standalone Spring Boot services reproduce the Job/Candidat/Candidature exercises locally. They are isolated from the CampusFind business microservices. Eureka is the existing server in `eureka-server`.

The project uses the repository's Spring Boot 4.1 / Spring Cloud 2025.1 baseline and Java 17. Candidate uses port 8091 instead of the workshop's 8081 because Room Reservation already uses 8081. The application service retains the workshop's Eureka name `canditature` and port 8085. Job uses Eureka name `JOB` and port 8082; Candidate registers as `CANDIDAT`.

## Start the services

Run these commands from `Backend` in separate PowerShell terminals:

```powershell
docker compose -f .\workshop-rabbitmq.yml up -d
.\eureka-server\mvnw.cmd -f .\eureka-server\pom.xml spring-boot:run
.\eureka-server\mvnw.cmd -f .\candidate-service\pom.xml spring-boot:run
.\eureka-server\mvnw.cmd -f .\job-service\pom.xml spring-boot:run
.\eureka-server\mvnw.cmd -f .\candidature-service\pom.xml spring-boot:run
```

RabbitMQ's management UI is at `http://localhost:15672` (default local credentials: `guest` / `guest`). Eureka is at `http://localhost:8761`. Wait for `CANDIDAT`, `JOB`, and `canditature` to appear before testing OpenFeign. The services use separate in-memory H2 databases by default.

## Create workshop data and verify the flows

Create a candidate and a job; the Job service publishes a text notification to the durable `jobQueue`, and Candidate logs it when consumed:

```powershell
curl.exe -X POST http://localhost:8091/mic1/candidates -H "Content-Type: application/json" -d "{\"firstname\":\"Badia\",\"lastname\":\"Abouhdid\",\"email\":\"badia@example.com\",\"address\":{\"street\":\"Avenue Habib Bourguiba\",\"houseNumber\":\"12B\",\"zipCode\":\"1001\"}}"
curl.exe -X POST http://localhost:8082/api/jobs -H "Content-Type: application/json" -d "{\"name\":\"Java Developer\",\"description\":\"Backend role\",\"available\":true}"
```

Use the returned candidate and job IDs in a candidature request. Candidature resolves both remote services through Eureka, not hard-coded URLs:

```powershell
curl.exe -X POST http://localhost:8085/mic3/candidature/applications -H "Content-Type: application/json" -d "{\"candidateId\":1,\"jobId\":1,\"motivation\":\"I am interested\"}"
curl.exe http://localhost:8085/mic3/candidature/applications/1
```

Useful workshop scenarios:

- Duplicate application returns `409 Conflict`.
- `PATCH http://localhost:8082/api/jobs/1/availability?available=false`, then submit a new application to that job: `409 Conflict`.
- An unknown candidate or job returns `404`; a future application date returns `400`.
- `GET /mic3/candidature/candidat/{id}` demonstrates the direct Feign call to Candidate.
- Stop Candidate or Job and make a Feign request to see `503 Service Unavailable`.

For an alternate candidate instance, set the environment variable in a separate PowerShell terminal before starting it:

```powershell
$env:SERVER_PORT = "9092"
.\eureka-server\mvnw.cmd -f .\candidate-service\pom.xml spring-boot:run
```

Eureka registration remains name-based, so Candidature does not need a URL change.

## Tests

From `Backend`, run each module's tests using the existing Maven wrapper:

```powershell
.\eureka-server\mvnw.cmd -f .\candidate-service\pom.xml test
.\eureka-server\mvnw.cmd -f .\job-service\pom.xml test
.\eureka-server\mvnw.cmd -f .\candidature-service\pom.xml test
```
