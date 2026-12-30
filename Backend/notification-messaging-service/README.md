# MS7 — Notification Service

Microservice **Node.js / Express / MongoDB / RabbitMQ** du projet CampusFind. Il reçoit les événements des autres microservices par RabbitMQ, enregistre une notification par destinataire dans MongoDB et les met à disposition du frontend par une API REST, via l'API Gateway.

Il suit le document de conception `Documentation/Technical/CampusFind_Notification_Service.pdf`.

| Élément | Valeur |
|---|---|
| Port | **8087** |
| Nom Eureka | `notification-service` (la Gateway route `/api/notifications/**` vers `lb://notification-service`) |
| Base | MongoDB `notifications_db` |
| File lue | `notifications.queue` (liée à `community.events`, `reservation.events`, `lostfound.events`, `issues.events` et `campusfind.notifications`) |
| File d'erreurs | `notifications.dlq` |

## Architecture

```
src/
├── server.js                    démarrage : stockage -> HTTP + Eureka -> worker RabbitMQ
├── app.js                       Express : /api/notifications, /actuator/health, /actuator/info
├── config.js                    ports, URL, noms des files (variables d'environnement)
├── eureka.js                    enregistrement dans Eureka
├── consumer/notification.consumer.js   worker RabbitMQ (ack, nouvelles tentatives, DLQ)
├── service/traitement.service.js       traitement d'un événement (doublons, préférences)
├── domain/evenement.js          contrat d'un événement + adaptateur Room Reservation
├── domain/enums.js              énumérations du diagramme de classes
├── models/                      Notification, PreferenceNotification, EvenementTraite, TentativeEnvoi
├── store/                       mongo.store.js (MongoDB) ou memoire.store.js (démo / tests)
├── middleware/identite.js       étudiant : jeton Keycloak (JWKS) ou entête X-Student-Id (démo)
└── routes/notification.routes.js       contrats d'API
```

## Contrat d'un événement (section 2.4 de la conception)

```json
{
  "eventId": "6f1c...",
  "sourceService": "study-community-service",
  "eventType": "NewGroupActivity",
  "occurredAt": "2026-12-21T14:00:00Z",
  "recipientIds": ["2", "3"],
  "payload": { "titre": "Nouvelle séance", "contenu": "...", "priorite": "NORMALE", "ressourceType": "GROUPE", "ressourceId": "4" }
}
```

L'événement actuel de **Room Reservation** (`reservation.confirmed` / `reservation.cancelled` avec `studentId`) est traduit automatiquement vers ce contrat (`domain/evenement.js`), sans modifier MS2.

**Student Expression** publie `PostCommented` dans l'exchange topic `campusfind.notifications`; la file `notifications.queue` est liée à cette clé.

Traitement d'un message :
1. JSON invalide ou contrat incomplet → **DLQ** (`notifications.dlq`).
2. Événement déjà traité (`serviceSource` + `eventId`) → ignoré (**pas de doublon**).
3. Une notification par destinataire, si ses **préférences** l'autorisent.
4. **ack** seulement après l'enregistrement. MongoDB arrêté → le message reste dans la file. Autre erreur → 3 tentatives, puis DLQ.

## API REST (via la Gateway : http://localhost:8090)

| Méthode | Endpoint | Fonction |
|---|---|---|
| GET | `/api/notifications/me` (`?statut=NON_LUE\|LUE\|ARCHIVEE`) | Mes notifications |
| GET | `/api/notifications/me/unread-count` | Nombre de non lues |
| PATCH | `/api/notifications/{id}/read` | Marquer comme lue |
| PATCH | `/api/notifications/me/read-all` | Tout marquer comme lu |
| PATCH | `/api/notifications/{id}/archive` | Archiver |
| GET | `/api/notifications/preferences/me` | Mes préférences |
| PUT | `/api/notifications/preferences/me` | Modifier mes préférences |

Identité : entête `X-Student-Id: 1` (mode démo, comme Study Community). Avec Keycloak : définir `KEYCLOAK_JWKS_URL`, le jeton `Authorization: Bearer` est alors vérifié et l'id vient du claim `sub`.

## Lancer (PowerShell)

```powershell
cd Backend\notification-messaging-service
npm install            # premiere fois seulement
npm start              # MongoDB requis (localhost:27017)
npm run start:memoire  # demo sans MongoDB (donnees perdues a l'arret)
```

MongoDB et RabbitMQ avec Docker : `docker compose -f docker-compose.infra.yml up -d mongo rabbitmq` (depuis la racine du projet).

Vérifier : http://localhost:8087/actuator/health et l'application `NOTIFICATION-SERVICE` dans Eureka (http://localhost:8761).

Publier un événement de test (sans Study Community) : `npm run publier-test -- 1`.

## Tests

```powershell
npm test
```
Les 7 tests utilisent le stockage en mémoire : ni MongoDB ni RabbitMQ ne sont nécessaires.

## Variables d'environnement

`PORT`, `STOCKAGE` (`mongo` / `memoire`), `MONGO_URL`, `RABBITMQ_URL`, `NOTIFICATION_QUEUE`, `NOTIFICATION_DLQ`, `MAX_TENTATIVES`, `EUREKA_ACTIVE`, `EUREKA_HOST`, `EUREKA_PORT`, `INSTANCE_HOST`, `INSTANCE_IP`, `KEYCLOAK_JWKS_URL`, `KEYCLOAK_ISSUER`, `MODE_DEMO`.
