# API Gateway CampusFind

Point d'entrée unique du frontend : **http://localhost:8090**. Le frontend Angular n'appelle que la Gateway, via le proxy `/api` de `proxy.conf.json`.

## Routes

Les routes sont déclarées **une seule fois**, dans `src/main/resources/application-<profil>.properties`. Il n'y a pas de `RouteLocator` en Java, ce qui évite les routes en double.

| Chemin | Microservice (nom Eureka) |
|---|---|
| `/api/community/**` | MS5 `study-community-service` |
| `/api/reservations/**`, `/api/study-spaces/**`, `/api/equipments/**` | MS2 `room-reservation-service` (load balancer **Random**) |
| `/api/annonces/**`, `/api/messages/**`, `/uploads/annonces/**` | MS3 `lost-found-service` |
| `/api/users/**` | MS1 `user-management-service` |
| `/api/notifications/**` | MS7 `notification-service` (Node.js) |
| `/api/publications/**` | MS4 `student-expression-service` |
| `/api/issues/**` | MS6 `campus-issues` |

## Deux modes (atelier API Gateway)

- **Eureka (par défaut)** : `lb://nom-du-service`, la Gateway demande l'adresse à Eureka.
- **Static** : URL fixes, sans Eureka. Chaque URL peut être changée par une variable d'environnement (par exemple `ROOM_RESERVATION_URI`).

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=static"
```

## Swagger unifié

http://localhost:8090/swagger-ui.html regroupe les documents OpenAPI de Study Community, Room Reservation et Lost & Found (routes `/<service>/v3/api-docs`).

## Vérifier les routes

- http://localhost:8090/actuator/gateway/routes : routes chargées
- http://localhost:8090/actuator/health

## Postman

Importez `postman/CampusFind API Gateway.postman_collection.json` et mettez la variable `gatewayUrl` à `http://localhost:8090`.

## Tests

```powershell
.\mvnw.cmd test
```

## Sécurité (Keycloak)

La Gateway exige un jeton Bearer du realm `user-management` sur les routes `/api/**` et le transmet aux microservices. `/api/users/**` est réservé à `ADMIN`, sauf `/api/users/me`. Restent publics : health, info, Swagger et les photos `/uploads/annonces/**`. `/actuator/gateway/routes` demande le rôle `ADMIN`.

Keycloak doit tourner sur le port 8180. Dans Postman, ajoutez un jeton Bearer aux requêtes.
