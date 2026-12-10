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
| Base de données | PostgreSQL (port 5433, base `campusfind_community`) |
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
| Mock User Management + Room Reservation | 8099 | `user-management-service`, `room-reservation-service` |
| RabbitMQ | 5672 / 15672 | — |
| Frontend | 4200 | — |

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
├── service/      Logique métier (CommunityService, SeanceService...)
├── domain/       Entités JPA et énumérations
├── repository/   Interfaces Spring Data JPA
├── client/       Clients OpenFeign (UserManagementClient, RoomReservationClient)
├── config/       RabbitMQConfig (queue + convertisseur JSON)
├── producer/     CommunityProducer (envoi des événements RabbitMQ)
└── dto/          DTO échangés avec les autres microservices
```

---

## 6. Endpoints REST principaux

Tous les endpoints commencent par `/api/community`. L'étudiant est identifié par l'entête **`X-Student-Id`**, en
attendant l'intégration de Keycloak. La documentation complète est disponible dans Swagger :
http://localhost:8085/swagger-ui.html

| Ressource | Méthodes et URL |
|---|---|
| Matières | `GET /subjects` · `GET/PUT/DELETE /subjects/{id}` · `POST /subjects` · `POST /subjects/{id}/deactivate` · `POST /subjects/{id}/activate` |
| Groupes | `GET /groups` (`?search=`, `?archives=true`) · `POST /groups` · `GET/PUT/DELETE /groups/{id}` · `POST /groups/{id}/archive` |
| Adhésions | `POST /groups/{id}/join` · `POST /groups/{id}/leave` · `GET /groups/{id}/members` · `POST .../members/{m}/decision` · `PUT .../members/{m}/role` · `POST .../members/{m}/transfer` · `POST .../members/{m}/remove` · `GET .../members/{m}/profile` |
| Messages | `GET/POST /groups/{id}/messages` · `GET/PUT/DELETE /messages/{id}` |
| Séances | `GET /sessions?groupId=` · `GET /sessions/mine` · `POST /sessions` · `GET/PUT/DELETE /sessions/{id}` · `POST /sessions/{id}/cancel` · `POST /sessions/{id}/complete` |
| Participations | `POST /sessions/{id}/join` · `POST /sessions/{id}/leave` · `GET /sessions/{id}/participants` · `PUT /sessions/{id}/participants/{p}/presence` |

Codes HTTP utilisés : `200`, `201` (création), `204` (suppression), `400` (donnée invalide), `401` (entête manquant),
`403` (droit insuffisant), `404` (introuvable), `409` (conflit métier), `502` / `503` (service distant en erreur ou
indisponible).

---

## 7. Communication synchrone (OpenFeign)

| Appel | Service appelé (nom Eureka) | Endpoint | Utilisation |
|---|---|---|---|
| Profil d'un membre | `user-management-service` | `GET /internal/users/{id}` | Onglet Membres → « Profil » |
| Réservation d'une salle | `room-reservation-service` | `POST /api/reservations` | Création d'une séance en présentiel |
| Disponibilité d'une salle | `room-reservation-service` | `GET /api/reservations/availability` | Page de test OpenFeign |

* Les clients sont déclarés avec `@FeignClient(name = "...")`, **sans URL** : Feign retrouve le service grâce à Eureka.
* Gestion des erreurs, comme dans l'atelier : ressource introuvable → **404**, service arrêté → **503**,
  réponse illisible → **502**.
* Les services User Management et Room Reservation de mes camarades n'étant pas encore terminés, je les ai
  simulés avec un **mock Node.js** (`Backend/mock-s6`) qui s'enregistre dans Eureka sous leurs noms. Quand les vrais
  services seront prêts, il suffira d'arrêter le mock, sans modifier le code Java.

---

## 8. Communication asynchrone (RabbitMQ)

Comme dans le TP RabbitMQ, Study Community joue le rôle de **producteur** :

* `RabbitMQConfig` déclare la queue durable **`notifications.queue`** ;
* `CommunityProducer` publie avec `rabbitTemplate.convertAndSend("notifications.queue", message)` (exchange par défaut) ;
* les messages sont en **JSON**, pour que le Notification Service puisse les enregistrer.

Exemple de message :
```json
{
  "eventId": "2b7c3c1e-...",
  "eventType": "community.message.created",
  "producer": "study-community-service",
  "recipientId": "roua.fatnassi",
  "title": "Nouveau message dans votre groupe",
  "message": "amine.benali a ecrit dans \"Revision Microservices\".",
  "resourceId": 7,
  "occurredAt": "2026-12-10T20:15:00Z"
}
```

Événements publiés : `group.member-joined`, `group.join-requested`, `group.join-approved`, `group.join-rejected`,
`group.member-removed`, `group.archived`, `group.deleted`, `message.created`, `session.created`,
`session.updated`, `session.joined`, `session.cancelled` (tous préfixés par `community.`).

Le Notification Service n'étant pas encore développé, les messages restent en attente (**Ready**) dans la queue. On
peut les consulter dans RabbitMQ Management (http://localhost:15672) ou dans la page « RabbitMQ (S7) » du
frontend.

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

Prérequis : Java 21, Node.js 18+, PostgreSQL (port 5433), RabbitMQ avec le plugin de management.

Ouvrir une fenêtre PowerShell par service, **dans cet ordre** :

```powershell
# 1. RabbitMQ (PowerShell en administrateur)
rabbitmq-plugins enable rabbitmq_management
rabbitmq-service start

# 2. Eureka Server
cd Backend\eureka-server
.\mvnw.cmd spring-boot:run

# 3. Mock User Management + Room Reservation
cd Backend\mock-s6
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

Le frontend permet de tester toutes les fonctionnalités :

* **Tableau de bord** : prochaines séances, mes groupes, demandes d'adhésion à traiter ;
* **Groupes d'étude** et page d'un groupe : onglets Discussion, Séances, Membres ;
* **Mes séances**, **Matières** ;
* **OpenFeign (S6)** et **RabbitMQ (S7)** : pages de test des communications.

En bas de la barre latérale, « Connecté en tant que » permet de changer d'étudiant (Roua, Amine, Sarra) pour
tester les droits. La **Console API** (en bas à droite) affiche le code HTTP de chaque requête.

Le scénario de test détaillé se trouve dans `Documentation/Technical/GUIDE_CORRECTION_STUDY_COMMUNITY.md`.

---

## 12. État d'avancement

| Partie | État |
|---|---|
| CRUD des 6 entités du diagramme | ✅ Réalisé |
| Persistance PostgreSQL | ✅ Réalisé |
| Enregistrement Eureka + Actuator | ✅ Réalisé |
| Routage par l'API Gateway | ✅ Réalisé |
| Communication synchrone OpenFeign | ✅ Réalisé (avec mock en attendant MS1 et MS2) |
| Communication asynchrone RabbitMQ (producteur) | ✅ Réalisé |
| Frontend de test | ✅ Réalisé |
| Consommateur Notification Service | ⏳ À réaliser par le groupe |
| Sécurité Keycloak (S8) | ⏳ À venir : remplacera l'entête `X-Student-Id` |
| Dockerisation (S9) | ⏳ À venir |

---

**Auteur :** Roua Fatnassi — Study Community Service (MS5) — projet CampusFind, Groupe 4
