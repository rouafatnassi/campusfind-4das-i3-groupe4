# Guide d'intégration CampusFind — Frontend, Gateway, Eureka, services réels, Notifications

Projet CampusFind · 4DAS · Groupe 4 · branche `feat/study-community`

Ce guide explique ce qui a été corrigé, comment l'installer, comment tout démarrer **avec les vrais services User Management et Room Reservation** (sans mock), et comment faire la démonstration.

---

## 1. Ce qui a été corrigé

| Partie | Problème trouvé | Correction |
|---|---|---|
| **Frontend** | Les pages de tous les services étaient mélangées dans `pages/`, les styles dans `styles.scss` et les routes dans `app.routes.ts` : chaque équipe modifiait les mêmes fichiers, d'où les conflits Git | Un dossier par service dans `features/`, avec ses routes, son API, ses modèles et son SCSS. Hors de ce dossier, une équipe ne touche qu'une ligne dans `app.routes.ts` et une fiche dans `core/services.ts` |
| **Frontend** | Trois identités différentes : `prenom.nom` (MS5) et `campusfind-user-id` saisi à la main (MS2, MS3) | Une seule session (`core/session.ts`) : l'id **numérique** de User Management, envoyé à tous les services par `core/identite.interceptor.ts` |
| **Frontend** | Connexion sans vérification, avec des noms écrits en dur | La connexion **vérifie l'id chez User Management** (un id inconnu est refusé) ; les noms affichés partout viennent de MS1 (`core/annuaire.ts`) |
| **Frontend** | Photos Lost & Found chargées sur `http://localhost:8083`, ce qui contournait la Gateway | Photos servies par la Gateway (`/uploads/annonces/**`) |
| **Frontend** | Pages de test (Console API, OpenFeign, RabbitMQ) restées après la fusion | Supprimées |
| **API Gateway** | Routes déclarées **deux fois** : en Java (`RouteLocator`) et dans `application-eureka.properties` | Routes déclarées une seule fois, dans les fichiers `.properties` (comme l'équipe MS2). Un test vérifie qu'il n'y a aucune route en double |
| **API Gateway** | Routes manquantes : `/api/messages/**` et photos de Lost & Found, `/api/notifications/**`, `/api/users/**`. MS6 était routé vers `campus-issues-service` alors qu'il s'enregistre sous `campus-issues`. Ancienne route `/api/spaces/**` | Toutes les routes ajoutées et corrigées, en mode Eureka et en mode static |
| **API Gateway** | Actuator configuré mais dépendance absente : `/actuator/health` et `/actuator/gateway/routes` ne répondaient pas | `spring-boot-starter-actuator` ajouté |
| **API Gateway** | README : port 8080 au lieu de 8090 | Corrigé. Swagger unifié : Study Community, Room Reservation, Lost & Found |
| **Eureka** | Pas d'erreur, mais un service arrêté restait affiché plusieurs minutes et la Gateway pouvait encore lui envoyer des requêtes | Réglages de développement : `enable-self-preservation=false`, éviction toutes les 5 s |
| **Study Community** | Appels Feign vers des endpoints qui n'existent pas chez les camarades (`/internal/users/{id}`, `/api/reservations/availability`, champs `salleId`/`debut`/`fin`) | **Contrats réels** : `GET /api/users/{id}` (avec jeton Keycloak), `POST /api/reservations` (`studentId`, `reservationDate`, `startTime`, `endTime`, `attendeeCount`, `sessionId`, `groupId`, `studySpaceId`), `POST /api/reservations/{id}/cancel` |
| **Study Community** | User Management refuse toute requête sans jeton Keycloak `ADMIN` | Jeton `client_credentials` (client `study-community-client`), **activé par défaut**, comme MS2 et MS3 |
| **Study Community** | La salle n'était jamais libérée quand une séance était annulée ou supprimée | Appel `cancel` vers Room Reservation |
| **Study Community** | Événements RabbitMQ envoyés un par destinataire, dans un format différent du document de conception du Notification Service | Un événement par action, exchange `community.events`, contrat `eventId` / `sourceService` / `eventType` / `recipientIds` / `payload` |
| **Study Community** | Ids étudiants textuels (`roua.fatnassi`), refusés par Room Reservation qui exige un id numérique | Ids numériques partout (`X-Student-Id: 1`) |
| **Notification Service** | Dossier vide dans le dépôt. La version reçue ne lisait pas les événements de Room Reservation et ne suivait pas la conception (préférences, DLQ, statuts) | Service complet, conforme à `CampusFind_Notification_Service.pdf`, branché sur la cloche du frontend |
| **Lost & Found** | `keycloak.client-secret=${KEYCLOAK_CLIENT_SECRET}` sans valeur par défaut : le service ne démarre pas sans cette variable. Commentaire coupé en deux dans `application.properties` | Valeur par défaut vide, commentaire réparé |
| **Mock `mock-s6`** | Simulait User Management et Room Reservation | **Supprimé** : Study Community appelle les vrais services |
| **Infrastructure** | Keycloak et MySQL à installer et configurer à la main | `docker-compose.infra.yml` démarre aussi Keycloak (realm importé automatiquement, avec les clients et le rôle `ADMIN`) et MySQL |
| **Dépôt** | Fichier parasite `tructure)#Uf03a...`, `Frontend/campusfind-web.zip`, `package-lock.json` vide à la racine, ancien consommateur de test (qui « volait » les messages du Notification Service) | Supprimés |

---

## 2. Architecture du frontend

```
Frontend/campusfind-web/src/app/
├── app.routes.ts            une ligne loadChildren par service (chargement à la demande)
├── core/                    COMMUN : session, annuaire (noms MS1), intercepteurs, registre des services, format, ui
├── components/              COMMUN : app-modal, app-avatar, app-icone
├── layout/app-shell.ts      COMMUN : menu, barre du haut, cloche des notifications
├── pages/                   COMMUN : accueil, connexion, kit-ui, tableau de bord
└── features/
    ├── study-community/     MS5 (Roua) : pages/, components/, .api, .models, .routes, .scss
    ├── room-reservation/    MS2 (Ranya)
    ├── lost-found/          MS3 (Oumayma)
    └── notifications/       MS7 : cloche, page, widget du tableau de bord
```

**Règle pour l'équipe :** chacun travaille dans `features/<son-service>/`. Hors de ce dossier, on ne modifie que sa ligne dans `app.routes.ts` et sa fiche dans `core/services.ts`. Le détail est dans `Frontend/campusfind-web/DESIGN_SYSTEM.md`, section 4.

Le thème (couleurs, polices, composants) est celui du template `campusfind-web` : `src/theme/campusfind-theme.scss` n'a pas changé, sauf deux petites classes ajoutées.

---

## 3. Communications entre services

```
Navigateur ──> Angular (proxy /api) ──> API Gateway :8090 ──Eureka──> microservices

SYNCHRONE (OpenFeign)
  Study Community ──GET  /api/users/{id} (+ jeton Keycloak)──> User Management (MS1)
  Study Community ──POST /api/reservations────────────────────> Room Reservation (MS2)
  Study Community ──POST /api/reservations/{id}/cancel─────────> Room Reservation (MS2)
  Room Reservation ─GET  /api/users/{id} (+ jeton Keycloak)──> User Management (MS1)

ASYNCHRONE (RabbitMQ)
  Study Community ──[community.events]─────┐
                                           ├──> notifications.queue ──> Notification Service ──> MongoDB
  Room Reservation ─[reservation.events]───┘                                     │
                                                                                 └──> GET /api/notifications/me (cloche)
```

Le navigateur ne peut pas appeler User Management directement, car MS1 exige le rôle Keycloak `ADMIN`. Pour la connexion et pour afficher les noms, le frontend passe donc par Study Community :

| Appel du frontend | Ce que fait Study Community |
|---|---|
| `GET /api/community/students/1` | Feign `GET /api/users/1` chez MS1. Renvoie `{ "id": "1", "nom": "Roua Fatnassi" }`, ou **404** si l'étudiant n'existe pas |
| `GET /api/community/students?ids=1,2,3` | Noms de plusieurs étudiants, avec un cache de 10 min. Si MS1 est arrêté : « Étudiant n°2 » |

---

## 4. Mettre à jour votre dépôt (PowerShell)

**4.1 Terminer la fusion en cours**, si ce n'est pas déjà fait :
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
git status
git commit -m "merge: integrate main into feat/study-community"
```
Si `git status` affiche `nothing to commit`, passez à l'étape suivante.

**4.2 Arrêter** tous les terminaux (`ng serve`, `mvnw`, `node`). Un fichier ouvert bloque la copie.

**4.3 Extraire le zip** dans `C:\Users\Mega-Pc\Downloads\campusfind-maj\`, puis copier dans le dépôt avec des chemins **absolus** :
```powershell
$src = "C:\Users\Mega-Pc\Downloads\campusfind-maj\campusfind-4das-i3-groupe4"
$dst = "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
robocopy $src $dst /MIR /XD .git .github .idea node_modules target .angular dist uploads /NFL /NDL /NP
```
`/MIR` supprime aussi les fichiers retirés (mock, anciennes pages de test, fichier parasite). Les dossiers `.git`, `.github`, `.idea`, `node_modules`, `target` et les photos `uploads` ne sont pas touchés.

**4.4 Vérifier, valider, envoyer :**
```powershell
cd $dst
git status
git add -A
git commit -m "feat: architecture frontend par service, integration reelle MS1/MS2, Notification Service, corrections Gateway/Eureka"
git push origin feat/study-community
```

---

## 5. Préparer l'infrastructure (une seule fois)

### 5.1 Avec Docker Desktop (recommandé)
Depuis la racine du projet :
```powershell
docker compose -f docker-compose.infra.yml up -d
```
Cette commande démarre :
* **Keycloak** sur http://localhost:8180 (admin / admin). Le realm `user-management` est importé automatiquement avec :
  * les rôles `ADMIN` et `STUDENT` ;
  * le client `user-management-client` (Postman) ;
  * les clients `study-community-client`, `room-reservation-client` et `lost-found-client`, avec le rôle `ADMIN` sur leur compte de service.
* **MySQL** (User Management).
* **PostgreSQL** sur le port 5433, avec les bases `campusfind_community`, `reservation_db` et `lost_found_db`.
* **RabbitMQ** et **MongoDB**.

Si PostgreSQL est déjà installé sur votre PC sur le port 5433, ne démarrez pas celui de Docker :
```powershell
docker compose -f docker-compose.infra.yml up -d keycloak mysql rabbitmq mongo
```
Créez alors les deux bases dans votre PostgreSQL (une erreur « already exists » n'est pas grave) :
```powershell
psql -h localhost -p 5433 -U community_app -d campusfind_community -c "CREATE DATABASE reservation_db;"
psql -h localhost -p 5433 -U community_app -d campusfind_community -c "CREATE DATABASE lost_found_db;"
```

### 5.2 Keycloak déjà installé (sans Docker)
Démarrez Keycloak sur le port 8180. Dans la console d'administration, choisissez **Create realm** et importez le fichier `Documentation/Technical/keycloak/user-management-realm.json`.

Si le realm `user-management` existe déjà (créé par Ahmed), créez seulement le client `study-community-client` :
1. **Clients → Create client**, Client ID `study-community-client`.
2. Activez **Client authentication** et **Service accounts roles**. Désactivez **Standard flow**.
3. Onglet **Service accounts roles** → **Assign role** → rôle realm `ADMIN`.
4. Onglet **Credentials** : copiez le secret, puis dans le terminal de Study Community : `$env:KEYCLOAK_CLIENT_SECRET = "le_secret"`.

Les secrets du fichier fourni sont des **secrets de développement** :

| Client | Secret |
|---|---|
| `study-community-client` | `study-community-dev-secret` |
| `room-reservation-client` | `room-reservation-dev-secret` |
| `lost-found-client` | `lost-found-dev-secret` |

Study Community utilise `study-community-dev-secret` par défaut. Pour Room Reservation et Lost & Found, il faut passer `KEYCLOAK_CLIENT_SECRET` (voir § 6).

### 5.3 Réinitialiser la base Study Community
Les anciennes données utilisent des ids textuels (`roua.fatnassi`) qui ne correspondent plus à personne. Videz les tables (Hibernate garde leur structure) :
```powershell
psql -h localhost -p 5433 -U community_app -d campusfind_community -c "TRUNCATE participations_seance, seances_revision, messages_groupe, adhesions_groupe, groupes_etude, matieres RESTART IDENTITY;"
```

---

## 6. Lancer tout le projet

Prérequis : Java 21, Node.js 18+, et l'infrastructure du § 5 démarrée. Ouvrez un terminal par ligne, **dans cet ordre** :

| # | Dossier | Commandes | Vérification |
|---|---|---|---|
| 1 | `Backend\eureka-server` | `.\mvnw.cmd spring-boot:run` | http://localhost:8761 |
| 2 | `Backend\user-management-service` | `.\mvnw.cmd spring-boot:run` | `USER-MANAGEMENT-SERVICE` dans Eureka (port 8081) |
| 3 | `Backend\room-reservation-service` | voir le bloc ci-dessous | `ROOM-RESERVATION-SERVICE` dans Eureka (port 8082) |
| 4 | `Backend\notification-messaging-service` | `npm install` puis `npm start` | http://localhost:8087/actuator/health |
| 5 | `Backend\study-community-service` | `$env:COMMUNITY_DB_PASSWORD="community_app"` puis `.\mvnw.cmd clean spring-boot:run` | http://localhost:8085/actuator/health |
| 6 | `Backend\lost-found-service` (facultatif) | voir le bloc ci-dessous | `LOST-FOUND-SERVICE` dans Eureka (port 8083) |
| 7 | `Backend\api-gateway` | `.\mvnw.cmd spring-boot:run` | http://localhost:8090/actuator/gateway/routes |
| 8 | `Frontend\campusfind-web` | `npm install` puis `npm start` | http://localhost:4200 |

**Room Reservation (terminal 3).** Sa configuration pointe vers le PostgreSQL de Ranya (port 5432, mot de passe `ranya`). On la redirige vers votre base avec des variables d'environnement, **sans modifier son code** :
```powershell
cd Backend\room-reservation-service
$env:SPRING_DATASOURCE_URL      = "jdbc:postgresql://localhost:5433/reservation_db"
$env:SPRING_DATASOURCE_USERNAME = "community_app"
$env:SPRING_DATASOURCE_PASSWORD = "community_app"
$env:KEYCLOAK_CLIENT_SECRET     = "room-reservation-dev-secret"
.\mvnw.cmd spring-boot:run
```

**Lost & Found (terminal 6, facultatif) :**
```powershell
cd Backend\lost-found-service
$env:SPRING_DATASOURCE_URL      = "jdbc:postgresql://localhost:5433/lost_found_db"
$env:SPRING_DATASOURCE_USERNAME = "community_app"
$env:SPRING_DATASOURCE_PASSWORD = "community_app"
$env:KEYCLOAK_CLIENT_SECRET     = "lost-found-dev-secret"
.\mvnw.cmd spring-boot:run
```

Attendez environ 30 secondes, le temps que les services s'enregistrent dans Eureka.

> **Ne lancez pas** les dossiers `eureka-server` et `api-gateway` qui sont **à l'intérieur** de `user-management-service`. Ce sont des copies d'Ahmed, et sa Gateway écoute sur 8082, le port de Room Reservation. Utilisez uniquement `Backend\eureka-server` et `Backend\api-gateway`.

---

## 7. Créer les données de démonstration (une seule fois)

Les étudiants sont enregistrés dans **User Management**, et les salles dans **Room Reservation**. Les deux bases sont vides au départ.

### 7.1 Étudiants (MS1, jeton Keycloak ADMIN)
Dans un nouveau terminal PowerShell :
```powershell
$jeton = (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/user-management/protocol/openid-connect/token" `
  -Body @{ grant_type = "client_credentials"; client_id = "study-community-client"; client_secret = "study-community-dev-secret" }).access_token
$h = @{ Authorization = "Bearer $jeton" }

$etudiants = @(
  @{ firstName = "Roua";   lastName = "Fatnassi"; pseudo = "roua";   email = "roua.fatnassi@esprit.tn" },
  @{ firstName = "Amine";  lastName = "Ben Ali";  pseudo = "amine";  email = "amine.benali@esprit.tn" },
  @{ firstName = "Sarra";  lastName = "Trabelsi"; pseudo = "sarra";  email = "sarra.trabelsi@esprit.tn" }
)
foreach ($e in $etudiants) {
  $e.password = "Campus2026!"; $e.role = "STUDENT"
  Invoke-RestMethod -Method Post -Uri "http://localhost:8081/api/users" -Headers $h -ContentType "application/json" -Body ($e | ConvertTo-Json)
}
Invoke-RestMethod -Uri "http://localhost:8081/api/users" -Headers $h | Format-Table id, firstName, lastName
```
Notez les **id** affichés à la fin (1, 2, 3 sur une base neuve). Ce sont les identifiants à saisir sur la page de connexion.

### 7.2 Salles (MS2, sans jeton)
```powershell
$salles = @(
  @{ name = "Salle B-201"; capacity = 20; spaceType = "CLASSROOM"; noiseLevel = "SILENT";   status = "ACTIVE";
     openingTime = "08:00:00"; closingTime = "20:00:00"; description = "Salle calme, tableau blanc";
     location = @{ block = "B"; floor = 2; roomName = "B-201" }; equipmentIds = @() },
  @{ name = "Labo C-105";  capacity = 16; spaceType = "COMPUTER_LAB"; noiseLevel = "MODERATE"; status = "ACTIVE";
     openingTime = "08:00:00"; closingTime = "18:00:00"; description = "16 postes";
     location = @{ block = "C"; floor = 1; roomName = "C-105" }; equipmentIds = @() },
  @{ name = "Amphi A";     capacity = 120; spaceType = "AMPHI"; noiseLevel = "NOISY"; status = "MAINTENANCE";
     openingTime = "08:00:00"; closingTime = "20:00:00"; description = "En travaux";
     location = @{ block = "A"; floor = 0; roomName = "Amphi A" }; equipmentIds = @() }
)
foreach ($s in $salles) {
  Invoke-RestMethod -Method Post -Uri "http://localhost:8090/api/study-spaces" -ContentType "application/json" -Body ($s | ConvertTo-Json -Depth 3)
}
```
La création passe par la Gateway (`8090`) : cela vérifie aussi la route de Room Reservation.

---

## 8. Scénarios de démonstration

Connexion : saisir l'id User Management (1 = Roua, 2 = Amine, 3 = Sarra). Les comptes déjà utilisés apparaissent ensuite comme raccourcis.

### 8.1 Connexion vérifiée par User Management (OpenFeign)
1. Saisir **99** → message « Aucun étudiant n°99 dans User Management ». Console de Study Community : `---> GET http://user-management-service/api/users/99` puis `<--- HTTP/1.1 404`.
2. Saisir **1** → connexion en **Roua Fatnassi**. Ce nom vient de MySQL (MS1), pas du frontend.

### 8.2 CRUD (Study Community)
1. **Matières** → créer `JAVA`, la modifier, la désactiver, la réactiver.
2. **Groupes d'étude** → créer « Java & Spring Boot » (public).
3. Dans le groupe : écrire un message, le modifier, le supprimer.

### 8.3 Communication synchrone (OpenFeign vers MS2)
1. Roua → groupe → **Séances** → « Planifier une séance » → mode **Présentiel**. La liste des salles vient de Room Reservation.
2. Choisir **Salle B-201**, demain 14:00–16:00 → la séance est **confirmée**, avec un numéro de réservation. Console de Study Community : `---> POST http://room-reservation-service/api/reservations`.
3. Page **Réservation d'espaces → Mes réservations** (module de Ranya) : la réservation apparaît, avec le même id étudiant.
4. Refaire la même salle de 15:00 à 17:00 → message « **Salle indisponible : Study space is already reserved during this period** » (le 409 de MS2, renvoyé par MS5).
5. **Amphi A** apparaît grisé dans la liste : Room Reservation le déclare en maintenance.
6. Onglet **Membres** → **Profil** d'un membre : profil lu chez User Management.
7. Arrêter Room Reservation (Ctrl+C), réessayer → **503 « Microservice distant indisponible »**.
8. Redémarrer MS2, puis annuler la séance → la réservation passe à `CANCELLED` dans « Mes réservations ».

### 8.4 Communication asynchrone (RabbitMQ)
1. Ouvrir http://localhost:15672 (guest / guest) → **Exchanges** : `community.events` et `reservation.events`. **Queues** : `notifications.queue` (1 consommateur : le Notification Service) et `notifications.dlq`.
2. **Arrêter le Notification Service** (Ctrl+C) : le nombre de consommateurs passe à 0.
3. Se connecter en Amine (2) et rejoindre le groupe de Roua → `notifications.queue` affiche **1 message Ready**. Avec **Get messages**, on voit le JSON `NewGroupActivity` et `recipientIds: ["1"]`.
4. **Redémarrer** le Notification Service → le message est consommé (Ready = 0). Console : `[TRAITE] study-community-service NewGroupActivity ... 1 notification(s) creee(s)`.
5. Se connecter en Roua → la **cloche** affiche 1. Au clic : « Amine Ben Ali a rejoint votre groupe », et le lien ouvre le groupe.
6. Roua planifie une séance en salle → Amine reçoit « Nouvelle séance » (Study Community), et Roua reçoit « Réservation de salle confirmée » (Room Reservation). On a donc **deux producteurs pour un seul consommateur**.
7. Page **Notifications** → Préférences → décocher « Groupes d'étude » → les nouvelles activités de groupe ne sont plus enregistrées.
8. MongoDB (Compass, `notifications_db`) : collections `notifications`, `processed_events`, `delivery_attempts` et `notification_preferences`.

---

## 9. Dépannage

| Symptôme | Cause | Solution |
|---|---|---|
| Connexion : « User Management ou Keycloak est indisponible » | MS1 arrêté, absent d'Eureka, ou Keycloak arrêté | Démarrer Keycloak (8180), puis MS1. Attendre qu'il apparaisse dans Eureka |
| Connexion : « User Management refuse l'accès à Study Community » | Le client `study-community-client` n'a pas le rôle `ADMIN`, ou le secret est faux | § 5.2, étapes 3 et 4 |
| Séance en présentiel : 503 | Room Reservation arrêté, ou il ne trouve pas Keycloak pour vérifier l'étudiant | Démarrer MS2 avec `KEYCLOAK_CLIENT_SECRET` (§ 6) |
| Séance : « Reservation refusee… outside study space opening hours » | Horaire hors des heures d'ouverture de la salle | Choisir un créneau entre `openingTime` et `closingTime` |
| Une séance sur campus doit commencer et finir le même jour | Room Reservation réserve une date et deux heures | Choisir un créneau sur une seule journée |
| `notifications.queue` : les messages restent **Ready** | Notification Service arrêté | `npm start` dans `Backend\notification-messaging-service` |
| Gateway : 503 sur `/api/...` | Service cible absent d'Eureka | Vérifier http://localhost:8761 |

---

## 10. À signaler à l'équipe

* **MS1 (Ahmed)** contient ses propres dossiers `eureka-server` et `api-gateway`. Sa Gateway écoute sur **8082**, le port de Room Reservation. Il faut lancer uniquement les serveurs communs.
* **MS2 (Ranya)** publie `reservation.confirmed` / `reservation.cancelled` avec `studentId`, et le Notification Service traduit ce format. À terme, MS2 peut publier directement le contrat commun (`sourceService`, `recipientIds`, `payload`). Ses identifiants de base sont écrits en dur : prévoir `${DB_URL:...}` comme MS1.
* **MS3 (Oumayma)** : RabbitMQ n'est pas encore branché (pas de dépendance AMQP). Pour apparaître dans la cloche, publier dans `notifications.queue` avec `sourceService: "lost-found-service"`.
* **MS6 (Wajdi)** s'enregistre sous le nom `campus-issues` (sans `-service`) : la Gateway utilise ce nom.
* Le fichier `Documentation/Technical/keycloak/user-management-realm.json` permet à toute l'équipe d'avoir le même Keycloak, avec les mêmes clients et les mêmes secrets de développement.

---

## 11. Ce qui a été vérifié

* **Frontend :** `ng build` (développement et production) sans erreur. Parcours complet testé dans un navigateur automatisé, avec le vrai code du Notification Service et des faux services qui répondent comme les contrats réels de MS1 et MS2. Le parcours couvre :
  * connexion vérifiée (id inconnu refusé, nom lu chez MS1) et comptes récents ;
  * matière, groupe et adhésion ;
  * cloche et page Notifications, préférences, archivage ;
  * séance avec salle et conflit 409 ;
  * page « Mes réservations » de MS2.

  Les 15 routes s'ouvrent sans erreur JavaScript.
* **Notification Service :** 7 tests automatiques (`npm test`) : doublons, adaptateur MS2, contrat invalide, préférences, API REST, santé.
* **Configuration :** fichier Keycloak (JSON), `docker-compose.infra.yml` et `pom.xml` validés.
* **Non exécuté ici :** le code Java (Study Community, Gateway) n'a pas pu être compilé dans mon environnement, car Maven Central y est bloqué. Sa syntaxe a été vérifiée. Avant la démo, lancez `.\mvnw.cmd clean test` dans `study-community-service` et dans `api-gateway`, et envoyez-moi la première erreur s'il y en a une.
