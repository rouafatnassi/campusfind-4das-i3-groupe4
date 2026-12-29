# Study Community Service (MS5) — CampusFind

> Microservice réalisé par **Roua Fatnassi** — 4DAS, Groupe 4 — Module Architecture Web Distribuée (2026-2027)

Le **Study Community Service** est le microservice de CampusFind qui permet aux étudiants de **réviser ensemble** :
créer des groupes d'étude par matière, échanger des messages, organiser des séances de révision (en ligne ou en
salle) et s'y inscrire.

---

## 1. Fonctionnalités

| Fonctionnalité | Description |
|---|---|
| Matières | Créer, consulter, modifier, désactiver / réactiver et supprimer une matière |
| Groupes d'étude | Créer un groupe public ou privé, le modifier, l'archiver, le supprimer, rechercher un groupe |
| Adhésions | Rejoindre un groupe (immédiat si public, sur validation si privé), accepter / refuser une demande, quitter, exclure un membre, nommer un modérateur, transférer la propriété |
| Messages | Discussion du groupe : envoyer, modifier, supprimer un message |
| Séances de révision | Planifier une séance (en ligne, présentiel ou hybride), la modifier, la terminer, l'annuler, la supprimer |
| Participations | S'inscrire / se désinscrire d'une séance, noter la présence (présent / absent) |
| Réservation de salle | Pour une séance sur campus, la salle est réservée auprès du service Room Reservation (**OpenFeign**) |
| Notifications | Chaque action importante publie un événement dans **RabbitMQ** pour le Notification Service |

---

## 2. Technologies

| Élément | Choix |
|---|---|
| Langage | Java 21 |
| Framework | Spring Boot 4.1.2, Spring Cloud 2025.1.4 |
| Base de données | PostgreSQL partagé (port 5433, base `campusfind_community`) |
| Découverte | Eureka Client |
| Communication synchrone | OpenFeign + Spring Cloud LoadBalancer |
| Communication asynchrone | RabbitMQ (Spring AMQP) |
| Observabilité | Spring Boot Actuator |
| Documentation API | Swagger / springdoc-openapi 3.1.0 |
| Frontend de test | Angular (dossier `Frontend/campusfind-web`) |

---

## 3. Place dans l'architecture

| Composant | Port | Nom Eureka |
|---|---|---|
| Eureka Server | 8761 | — |
| API Gateway | 8090 | `api-gateway` |
| **Study Community Service** | **8085** | **`study-community-service`** |
| User Management (MS1) | 8081 | `user-management-service` |
| Room Reservation (MS2) | 8082 | `room-reservation-service` |
| Notification Service (MS7) | 8087 | `notification-service` |
| Keycloak | 8180 | — |
| RabbitMQ | 5672 / 15672 | — |
| Frontend | 4200 | — |

Pour démarrer PostgreSQL et initialiser les bases de tous les microservices, suivre `Backend/DATABASE.md`. Le service utilise les valeurs locales par défaut, sans variables d'environnement à saisir dans IntelliJ.

Toutes les requêtes du frontend passent par la Gateway : `http://localhost:8090/api/community/**` est routé vers
`lb://study-community-service`.

---

## 4. Modèle de données (diagramme de classes)

Le code respecte mon diagramme de classes : **7 entités JPA** et **7 énumérations**.

| Entité | Table PostgreSQL | Relation |
|---|---|---|
| `Matiere` | `matieres` | 1 matière → 0..* groupes |
| `GroupeEtude` | `groupes_etude` | 1 groupe → 0..* adhésions, messages, séances |
| `AdhesionGroupe` | `adhesions_groupe` | unique (groupe, étudiant) |
| `MessageGroupe` | `messages_groupe` | suppression logique (`supprimeLe`) |
| `SeanceRevision` | `seances_revision` | 1 séance → 0..* participations |
| `ParticipationSeance` | `participations_seance` | unique (séance, étudiant) |

Énumérations : `VisibiliteGroupe`, `StatutGroupe`, `RoleMembre`, `StatutAdhesion`, `ModeSeance`, `StatutSeance`,
`StatutParticipation`.

Les relations sont représentées par des identifiants (`groupeId`, `seanceId`…), comme dans le diagramme. Les
étudiants (`etudiantId`) sont des identifiants venant du service User Management : ils ne sont pas stockés dans ma
base.

---

## 5. Organisation du code

```
src/main/java/study_community_service/
├── StudyCommunityServiceApplication.java   @EnableDiscoveryClient + @EnableFeignClients
├── api/          Contrôleurs REST, DTO de requête, gestion des erreurs (ApiErrors)
├── controller/   Endpoint de démonstration OpenFeign (S6)
├── service/      Logique métier (CommunityService, SeanceService, Annuaire des noms MS1...)
├── domain/       Entités JPA et énumérations
├── repository/   Interfaces Spring Data JPA
├── client/       Clients OpenFeign (UserManagementClient, RoomReservationClient)
├── config/       RabbitMQConfig (exchange community.events + queue + convertisseur JSON)
├── security/     Jeton Keycloak pour appeler User Management (KeycloakFeignConfig)
├── producer/     CommunityProducer (envoi des événements RabbitMQ)
└── dto/          DTO échangés avec les autres microservices
```

---

## 6. Endpoints REST principaux

Tous les endpoints commencent par `/api/community`. L'étudiant est identifié par l'entête **`X-Student-Id`** (son
identifiant **numérique** User Management, par exemple `1`), en attendant l'intégration de Keycloak. La documentation complète est disponible dans Swagger :
http://localhost:8085/swagger-ui.html

| Ressource | Méthodes et URL |
|---|---|
| Matières | `GET /subjects` · `GET/PUT/DELETE /subjects/{id}` · `POST /subjects` · `POST /subjects/{id}/deactivate` · `POST /subjects/{id}/activate` |
| Groupes | `GET /groups` (`?search=`, `?archives=true`) · `POST /groups` · `GET/PUT/DELETE /groups/{id}` · `POST /groups/{id}/archive` |
| Adhésions | `POST /groups/{id}/join` · `POST /groups/{id}/leave` · `GET /groups/{id}/members` · `POST .../members/{m}/decision` · `PUT .../members/{m}/role` · `POST .../members/{m}/transfer` · `POST .../members/{m}/remove` · `GET .../members/{m}/profile` |
| Messages | `GET/POST /groups/{id}/messages` · `GET/PUT/DELETE /messages/{id}` |
| Séances | `GET /sessions?groupId=` · `GET /sessions/mine` · `POST /sessions` · `GET/PUT/DELETE /sessions/{id}` · `POST /sessions/{id}/cancel` · `POST /sessions/{id}/complete` |
| Participations | `POST /sessions/{id}/join` · `POST /sessions/{id}/leave` · `GET /sessions/{id}/participants` · `PUT /sessions/{id}/participants/{p}/presence` |
| Étudiants (lus chez MS1) | `GET /students/{id}` (connexion, 404 si inconnu) · `GET /students?ids=1,2,3` (noms affichés) |

Codes HTTP utilisés : `200`, `201` (création), `204` (suppression), `400` (donnée invalide), `401` (entête manquant),
`403` (droit insuffisant), `404` (introuvable), `409` (conflit métier ou salle déjà prise), `422` (réservation refusée
par Room Reservation : horaires, capacité), `502` / `503` (service distant en erreur ou indisponible).

---

## 7. Communication synchrone (OpenFeign)

Les chemins et les champs JSON sont **ceux des vrais services** de mes camarades.

| Appel | Service appelé (nom Eureka) | Endpoint | Utilisation |
|---|---|---|---|
| Profil d'un membre | `user-management-service` (MS1) | `GET /api/users/{id}` | Onglet Membres → « Profil », noms dans les notifications |
| Réservation d'une salle | `room-reservation-service` (MS2) | `POST /api/reservations` | Création d'une séance en présentiel ou hybride |
| Libération de la salle | `room-reservation-service` (MS2) | `POST /api/reservations/{id}/cancel` | Annulation ou suppression de la séance |
| Vérification d'une salle | `room-reservation-service` (MS2) | `GET /api/study-spaces/{id}` + `GET /api/reservations` | `GET /api/community/s6/verifier` (Swagger) |

* Les clients sont déclarés avec `@FeignClient(name = "...")`, **sans URL** : Feign retrouve le service grâce à Eureka.
* Corps envoyé à Room Reservation : `studentId`, `reservationDate`, `startTime`, `endTime`, `attendeeCount`,
  `sessionId` (id de la séance), `groupId` (id du groupe), `studySpaceId` (la salle).
* Gestion des erreurs, comme dans l'atelier : introuvable → **404**, salle déjà prise → **409**, demande refusée → **422**,
  service arrêté → **503**, autre erreur → **502**. Le message renvoyé par l'autre service est affiché à l'étudiant.
* User Management exige un jeton Keycloak avec le rôle `ADMIN` : `KeycloakFeignConfig` l'ajoute à chaque appel
  (flux `client_credentials`, client `study-community-client`), comme Room Reservation et Lost & Found.
* Le frontend ne peut pas appeler MS1 lui-même. Study Community lui fournit donc l'annuaire des étudiants :
  `GET /api/community/students/{id}` (connexion : 404 si l'étudiant n'existe pas) et
  `GET /api/community/students?ids=1,2` (noms affichés partout, avec un cache de 10 min).
* Aucun mock : les appels vont aux **vrais** services User Management et Room Reservation, retrouvés par Eureka.

---

## 8. Communication asynchrone (RabbitMQ)

Comme dans le TP RabbitMQ, Study Community joue le rôle de **producteur**, et le Notification Service (MS7,
`Backend/notification-messaging-service`) celui de **consommateur** :

```
Study Community --(community.activity.new)--> [community.events] --(community.#)--> notifications.queue --> Notification Service --> MongoDB
```

* `RabbitMQConfig` déclare l'exchange topic **`community.events`**, la queue durable **`notifications.queue`** et leur liaison ;
* `CommunityProducer` publie **un seul événement par action**, avec la liste de ses destinataires ;
* le format respecte le contrat du document de conception du Notification Service.

Exemple de message :
```json
{
  "eventId": "2b7c3c1e-...",
  "sourceService": "study-community-service",
  "eventType": "NewGroupActivity",
  "occurredAt": "2026-12-21T14:15:00Z",
  "recipientIds": ["2", "3"],
  "payload": {
    "action": "session.created",
    "titre": "Nouvelle séance de révision",
    "contenu": "Roua Fatnassi a planifie la seance \"Spring Data\" le 23/12 a 14:00.",
    "priorite": "NORMALE",
    "ressourceType": "GROUPE",
    "ressourceId": "4"
  }
}
```

`eventType` vaut **`NewGroupActivity`** (clé `community.activity.new`) ou **`GroupSessionCancelled`** (clé
`community.session.cancelled`). Le détail est dans `payload.action` : `group.member-joined`, `group.join-requested`,
`group.join-approved`, `group.join-rejected`, `group.member-removed`, `group.archived`, `group.deleted`,
`message.created`, `session.created`, `session.updated`, `session.joined`, `session.cancelled`.

Si le Notification Service est arrêté, les messages restent en attente (**Ready**) dans `notifications.queue`
(visible dans RabbitMQ Management, http://localhost:15672) et sont traités dès son redémarrage.

---

## 9. Configuration

Le fichier `src/main/resources/application.properties` contient toute la configuration :
PostgreSQL, Eureka, Actuator, OpenFeign, RabbitMQ et Swagger.

Le mot de passe PostgreSQL n'est pas écrit dans le code : il est lu dans une variable d'environnement.
```powershell
$env:COMMUNITY_DB_PASSWORD = "mon_mot_de_passe"
```

---

## 10. Lancer le projet (Windows PowerShell)

Prérequis : Java 21, Node.js 18+, PostgreSQL (port 5433), RabbitMQ avec le plugin de management, Keycloak (port 8180)
avec le realm `user-management`. Le plus simple : `docker compose -f docker-compose.infra.yml up -d` à la racine
(Keycloak, MySQL, PostgreSQL, RabbitMQ, MongoDB). La procédure complète, avec la création des étudiants et des salles,
se trouve dans `Documentation/Technical/GUIDE_INTEGRATION_CAMPUSFIND.md`.

Ouvrir une fenêtre PowerShell par service, **dans cet ordre** :

```powershell
# 1. RabbitMQ (PowerShell en administrateur)
rabbitmq-plugins enable rabbitmq_management
rabbitmq-service start

# 2. Eureka Server
cd Backend\eureka-server
.\mvnw.cmd spring-boot:run

# 3. User Management (MS1) puis Room Reservation (MS2)
#    (commandes completes, avec les variables d'environnement : GUIDE_INTEGRATION_CAMPUSFIND.md, section 6)
cd Backend\user-management-service
.\mvnw.cmd spring-boot:run

# 3 bis. Notification Service (MongoDB demarre, ou : npm run start:memoire)
cd Backend\notification-messaging-service
npm install      # premiere fois seulement
npm start

# 4. Study Community Service
cd Backend\study-community-service
$env:COMMUNITY_DB_PASSWORD = "mon_mot_de_passe"
.\mvnw.cmd clean spring-boot:run

# 5. API Gateway
cd Backend\api-gateway
.\mvnw.cmd spring-boot:run

# 6. Frontend
cd Frontend\campusfind-web
npm install      # premiere fois seulement
npm start
```

Attendre environ 30 secondes (enregistrement dans Eureka), puis ouvrir http://localhost:4200.

| Vérification | Adresse |
|---|---|
| Application | http://localhost:4200 |
| Eureka | http://localhost:8761 |
| RabbitMQ Management | http://localhost:15672 (guest / guest) |
| Santé du service | http://localhost:8085/actuator/health |
| Swagger | http://localhost:8085/swagger-ui.html |

Tests unitaires (sans PostgreSQL ni RabbitMQ, grâce à H2) :
```powershell
cd Backend\study-community-service
.\mvnw.cmd clean test
```

---

## 11. Tester avec le frontend

Le code de Study Community se trouve dans `Frontend/campusfind-web/src/app/features/study-community/`
(pages, composants, API, routes et styles). Il permet de tester toutes les fonctionnalités :

* **Tableau de bord** : widget Study Community (prochaines séances, mes groupes, demandes d'adhésion) ;
* **Groupes d'étude** et page d'un groupe : onglets Discussion, Séances, Membres ;
* **Mes séances**, **Matières** ;
* **Cloche** (barre du haut) et page **Notifications** : les événements RabbitMQ arrivent en direct.

Sur la page de connexion, on saisit l'id d'un étudiant de User Management (MS1). L'id est vérifié chez MS1 par
OpenFeign : un id inconnu est refusé, et le nom affiché est celui enregistré dans User Management.

---

## 12. État d'avancement

| Partie | État |
|---|---|
| CRUD des 6 entités du diagramme | ✅ Réalisé |
| Persistance PostgreSQL | ✅ Réalisé |
| Enregistrement Eureka + Actuator | ✅ Réalisé |
| Routage par l'API Gateway | ✅ Réalisé |
| Communication synchrone OpenFeign | ✅ Réalisé avec les vrais MS1 (jeton Keycloak) et MS2 |
| Communication asynchrone RabbitMQ (producteur) | ✅ Réalisé |
| Frontend de test | ✅ Réalisé |
| Notification Service (consommateur Node.js + MongoDB) | ✅ Réalisé et branché sur la cloche du frontend |
| Sécurité Keycloak (S8) | ⏳ À venir : remplacera l'entête `X-Student-Id` |
| Dockerisation (S9) | ⏳ À venir |

---

**Auteur :** Roua Fatnassi — Study Community Service (MS5) — projet CampusFind, Groupe 4
