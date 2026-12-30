# Validation 2 « Applications Web Distribuées » : CampusFind

Roua Fatnassi · MS5 Study Community · 4DAS · Groupe 4

Ce document contient quatre choses :
1. le **bilan de la grille** : chaque critère est-il couvert, et comment le prouver ;
2. les **corrections faites** pour combler les manques ;
3. le **lancement du projet** étape par étape ;
4. le **scénario de démonstration** et les **questions** probables.

---

## 1. Bilan de la grille

Légende : ✅ couvert · ⚠️ couvert, avec un point à connaître ou à faire avant la validation.

### Travail individuel (9 pts) : Study Community

| # | Critère | État | Preuve à montrer |
|---|---|---|---|
| 1 | **Microservice (1 pt)** : tourne dans Docker avec sa propre base, enregistré dans Eureka, appelé via la Gateway avec un jeton, CRUD complet, règles métier, couches, erreurs et codes HTTP | ✅ | `docker compose ps` (cf-study-community + base `campusfind_community`) ; Eureka : STUDY-COMMUNITY-SERVICE ; appel `/api/community/...` sur :8090 avec jeton (200) et sans jeton (401). CRUD complet de 6 entités : Matière, Groupe, Adhésion, Message, Séance, Participation. Packages `api / service / domain / repository / client / producer` ; `ApiErrors` renvoie 400, 401, 403, 404, 409, 502 et 503 |
| 2 | **Documentation (1 pt)** : Swagger accessible via la Gateway (endpoints, schémas, codes, jeton bearer) | ✅ *(corrigé)* | http://localhost:8090/swagger-ui.html → « Study Community Service » → bouton **Authorize** (bearer JWT) → **Try it out** passe par la Gateway |
| 3 | **Contribution Git (1 pt)** | ✅ | 33 commits sur la période (`git log --author="Roua"`), branche `feat/study-community` et fusions de `main` |
| 4 | **Réponses aux questions (4 pts)** | ⚠️ | À préparer : section 6 de ce document |
| 5 | **Valeur ajoutée (2 pts)** | ✅ *(complété)* | Images sur Docker Hub (`rouaf/...`), déploiement cloud avec **GitHub Codespaces** (Killercoda demande désormais une carte, Play with Docker a fermé), **CI/CD GitHub Actions** (`.github/workflows/study-community-ci.yml`), **monitoring Prometheus + Grafana** (`monitoring/`, ports 9090 et 3000) |

### Travail d'équipe (11 pts) : même note pour tous

| # | Critère | État | Preuve à montrer |
|---|---|---|---|
| 6 | **Spring Cloud (2 pts)** : tous les MS dans Eureka, tous les appels via la Gateway (`lb://`) | ✅ | http://localhost:8761 ; `application-eureka.properties` de la Gateway : 10 routes `lb://` ; le front n'appelle que `/api` (Nginx → Gateway) |
| 7 | **Keycloak (1,5 pt)** : realm, clients, deux rôles ou plus, JWT validé, 401 et 403 démontrés, realm exporté | ✅ *(complété)* | Realm `user-management`, rôles `STUDENT` et `ADMIN`, 4 clients ; la Gateway valide le JWT ; **401** sans jeton, **403** avec un jeton STUDENT sur `/api/users` ; fichier exporté `Documentation/Technical/keycloak/user-management-realm.json` |
| 8 | **Communication (3 pts)** : OpenFeign par nom Eureka avec gestion d'erreurs, RabbitMQ démontré | ✅ | MS5 → MS1 (`/api/users/{id}`, `/api/users/me`) et MS5 → MS2 (réserver, annuler) ; 404, 409 et 503 gérés ; RabbitMQ : `community.events` → `notifications.queue` → MS7 |
| 9 | **Docker Compose (2 pts)** : `docker compose up` lance **tout** (MS, bases, Eureka, Gateway, Keycloak), avec réseau, variables, volumes et ordre de démarrage | ✅ *(corrigé)* | Le compose lançait seulement une partie de l'application. Il lance maintenant les **15 conteneurs** : Keycloak, MySQL, MS1 et MS6 compris. Montrer `depends_on` + `healthcheck`, les volumes et les variables |
| 10 | **MS partagé (1,5 pt)** : technologie avancée utile, dans Eureka, routé et sécurisé par la Gateway, utilisé par d'autres services ou le front | ✅ | **Notification Service** (Node.js + MongoDB + RabbitMQ) : enregistré dans Eureka (`eureka-js-client`), route `lb://notification-service`, protégé par le jeton de la Gateway ; alimenté par MS5, MS2, MS3 et MS6 ; utilisé par la cloche du front |
| 11 | **Front et démo (1 pt)** : authentification Keycloak, API via la Gateway, scénario traversant plusieurs services | ✅ | Connexion Keycloak (`keycloak-js`, PKCE) ; scénario de la section 5 (MS5 → MS1, MS2, RabbitMQ et MS7) |

---

## 2. Corrections apportées dans cette version

| Fichier | Pourquoi |
|---|---|
| `docker-compose.yml` | **Critère 9.** Ajout de Keycloak (import automatique du realm), MySQL, User Management (MS1) et Campus Issues (MS6). Gateway, MS1 et MS6 : émetteur `localhost:8180` et clés lues sur `keycloak:8180`. MS2, MS3 et MS5 : jeton technique demandé à `keycloak:8180`. Volumes `pg-data`, `mysql-data`, `mongo-data` et `lostfound-uploads` |
| `docker-compose.killercoda.yml` | Même contenu sans `build:`, pour le cloud |
| `Backend/user-management-service/Dockerfile` | Manquait (requis par le critère 9). **À valider par Ahmed** |
| `docker/postgres-init/01-bases-equipe.sql` | Ajout de `issues_db` (MS6) |
| `Documentation/Technical/keycloak/user-management-realm.json` | **Critère 7.** Inscription autorisée (le front a un bouton « S'inscrire ») ; rôle `STUDENT` par défaut ; 4 comptes de démonstration avec des **id fixes** (ils survivent aux redémarrages de Keycloak sans erreur « Email déjà utilisé » dans MS1) ; *direct access grants* activé pour obtenir un jeton en ligne de commande (démonstration 401/403) |
| `StudyCommunityServiceApplication.java` | **Critère 2.** Swagger avec le schéma `bearer-jwt` (bouton Authorize) et le serveur `/`, pour que « Try it out » passe par la Gateway |
| `client/UserProfileClient.java` + `service/ActorContext.java` | **Critères 1 et 7.** Study Community **utilise le jeton** : il demande à MS1 (`GET /api/users/me`, OpenFeign, même jeton) l'id de la personne connectée. L'entête `X-Student-Id` n'est plus cru quand un jeton est présent, donc impossible de se faire passer pour un autre étudiant. Sans jeton (tests directs sur :8085), le mode démo reste possible |
| `.github/workflows/study-community-ci.yml` | **Critère 5.** CI/CD : compilation, tests, image Docker, et publication sur Docker Hub depuis `main` |
| `.env.example` | Secrets Keycloak de développement |

---

## 3. Mettre à jour le dépôt

Extrayez `campusfind-validation2.zip` dans `C:\Users\Mega-Pc\Downloads\campusfind-validation2\`, puis :
```powershell
$src = "C:\Users\Mega-Pc\Downloads\campusfind-validation2\campusfind-4das-i3-groupe4"
$dst = "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
robocopy $src $dst /E /NFL /NDL /NP
cd $dst
git status
```
Mettez ensuite votre `.env` à jour :
```powershell
Set-Content .env "DOCKER_USER=rouaf`nROOM_KEYCLOAK_SECRET=room-reservation-dev-secret`nLOSTFOUND_KEYCLOAK_SECRET=lost-found-dev-secret"
Get-Content .env
```
Enfin, commitez et poussez :
```powershell
git add docker-compose.yml docker-compose.killercoda.yml .env.example docker/postgres-init `
        Documentation/Technical/keycloak/user-management-realm.json Documentation/Technical/GUIDE_VALIDATION2_CAMPUSFIND.md `
        Backend/user-management-service/Dockerfile .github/workflows/study-community-ci.yml `
        Backend/study-community-service/src/main/java/study_community_service/StudyCommunityServiceApplication.java `
        Backend/study-community-service/src/main/java/study_community_service/service/ActorContext.java `
        Backend/study-community-service/src/main/java/study_community_service/client/UserProfileClient.java
git commit -m "feat: validation 2 - compose complet (Keycloak, MS1, MS6), Swagger bearer, identite par jeton, CI GitHub Actions"
git push origin feat/study-community
```
Prévenez l'équipe sur trois points :
* Ahmed : il y a un Dockerfile pour MS1 ;
* le realm exporté a changé ;
* le compose lance maintenant tout le monde.

---

## 4. Lancer tout le projet (Docker)

### 4.1 Prérequis
* Docker Desktop démarré (« Engine running »), Java 21 (pour les `mvnw`).
* **Ports libres.** Fermez les terminaux `mvnw`, `npm` et IntelliJ (bouton carré rouge), puis lancez :
  ```powershell
  cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
  docker compose -f docker-compose.infra.yml down
  ```
  Dans un PowerShell **administrateur** : `net stop RabbitMQ`.

### 4.2 Générer les jar (7 services Spring)
Campus Issues compile lui-même dans son Dockerfile. Le Notification Service et le front n'en ont pas besoin.
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4\Backend"
foreach ($s in "eureka-server","config-server","api-gateway","user-management-service",
               "room-reservation-service","lost-found-service","study-community-service") {
  Write-Host "===== $s =====" -ForegroundColor Cyan
  Push-Location $s
  .\mvnw.cmd clean install -DskipTests
  if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Echec du build de $s" }
  Pop-Location
}
Get-ChildItem */target/*-0.0.1-SNAPSHOT.jar | Select-Object Name
cd ..
```
La liste doit afficher **7 jar**.

### 4.3 Lancer
Pour une démo propre, repartez de bases neuves : la base `issues_db` et les comptes de démonstration doivent être créés.
```powershell
docker compose down -v
docker compose up -d --build
docker compose ps
```
Attendez **1 à 2 minutes**, le temps que Keycloak et les services Java démarrent. Les 15 conteneurs doivent être `Up`.

### 4.4 Vérifier
| Lien | Attendu |
|---|---|
| http://localhost:8761 | USER-MANAGEMENT-SERVICE, ROOM-RESERVATION-SERVICE, LOST-FOUND-SERVICE, STUDY-COMMUNITY-SERVICE, CAMPUS-ISSUES, NOTIFICATION-SERVICE, API-GATEWAY |
| http://localhost:8180 | Keycloak (admin / admin) → realm `user-management` |
| http://localhost:8090/swagger-ui.html | Swagger unifié |
| http://localhost:15672 | RabbitMQ (guest / guest) |
| http://localhost:4200 | CampusFind |

### 4.5 Comptes de démonstration (realm exporté)
| Utilisateur | Mot de passe | Rôle |
|---|---|---|
| `roua.fatnassi` | `Campus2026!` | STUDENT |
| `amine.benali` | `Campus2026!` | STUDENT |
| `sarra.trabelsi` | `Campus2026!` | STUDENT |
| `admin.campus` | `Campus2026!` | ADMIN |

À la **première connexion**, User Management crée le profil (id numérique) à partir du jeton. Connectez **chaque compte une fois** avant la démo, pour que les id existent dans MS1.

### 4.6 Créer une salle (MS2), une seule fois
```powershell
$admin = (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/user-management/protocol/openid-connect/token" `
  -Body @{ grant_type="password"; client_id="user-management-client"; username="admin.campus"; password="Campus2026!" }).access_token
$salle = @{ name="Salle B-201"; capacity=20; spaceType="CLASSROOM"; noiseLevel="SILENT"; status="ACTIVE";
  openingTime="08:00:00"; closingTime="20:00:00"; description="Salle calme";
  location=@{ block="B"; floor=2; roomName="B-201" }; equipmentIds=@() }
Invoke-RestMethod -Method Post -Uri "http://localhost:8090/api/study-spaces" -Headers @{ Authorization="Bearer $admin" } `
  -ContentType "application/json" -Body ($salle | ConvertTo-Json -Depth 3)
```

---

## 5. Scénario de démonstration (environ 12 minutes)

Ouvrez à l'avance les onglets Eureka, RabbitMQ (Queues), Keycloak, Swagger et CampusFind, ainsi qu'un terminal PowerShell à la racine du projet.

### Étape 1 : l'infrastructure (critères 6 et 9), 2 min
1. `docker compose ps` : les 15 conteneurs. Dans `docker-compose.yml`, montrez :
   * `depends_on` avec `condition: service_healthy` (ordre de démarrage) ;
   * les `healthcheck` ;
   * les `volumes` ;
   * les variables qui remplacent `localhost` par le nom du service (`postgres`, `eureka-server`, `keycloak`).
2. **Eureka** (:8761) : tous les services sont enregistrés.
3. `Backend/api-gateway/src/main/resources/application-eureka.properties` : routes `lb://study-community-service`, `lb://notification-service`, etc.

### Étape 2 : la sécurité Keycloak (critère 7), 2 min
```powershell
# 401 : sans jeton
curl.exe -s -o NUL -w "%{http_code}`n" http://localhost:8090/api/community/subjects

# Jeton d'un ETUDIANT
$roua = (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/user-management/protocol/openid-connect/token" `
  -Body @{ grant_type="password"; client_id="user-management-client"; username="roua.fatnassi"; password="Campus2026!" }).access_token

# 200 : avec jeton
curl.exe -s -o NUL -w "%{http_code}`n" -H "Authorization: Bearer $roua" http://localhost:8090/api/community/subjects

# 403 : un ETUDIANT sur une route ADMIN
curl.exe -s -o NUL -w "%{http_code}`n" -H "Authorization: Bearer $roua" http://localhost:8090/api/users
```
Les trois commandes affichent **401**, puis **200**, puis **403**.

Ensuite, dans Keycloak :
* realm `user-management` → **Realm roles** : `ADMIN` et `STUDENT` ;
* **Clients** : `user-management-client` (front, PKCE) et les 3 clients techniques (`client_credentials`) ;
* le fichier exporté `Documentation/Technical/keycloak/user-management-realm.json`.

Pour montrer le contenu du jeton, collez `$roua` sur https://jwt.io : `realm_access.roles`, `iss` et `exp`.

### Étape 3 : le front et le CRUD (critères 1 et 11), 2 min
1. http://localhost:4200 → **Se connecter** → page Keycloak → `roua.fatnassi`.
2. **Matières** : créer `JAVA`, la modifier, la désactiver, la réactiver. Recréer `JAVA` → **409** (règle métier : code unique).
3. **Groupes** : créer « Java & Spring Boot » (public), puis écrire un message.
4. Dans l'onglet F12 → **Network**, montrez que les requêtes partent vers `/api/community/...` avec `Authorization: Bearer ...`. Elles passent par Nginx, puis par la Gateway.

### Étape 4 : la communication synchrone, OpenFeign (critère 8), 2 min
1. Groupe → **Membres** → **Profil** : le profil vient de **MS1**. Console MS5 : `docker compose logs -f study-community-service` affiche `---> GET http://user-management-service/api/users/1`. L'URL contient le **nom Eureka**, pas de port.
2. **Séances** → Planifier → **Présentiel** → Salle B-201, demain 14:00–16:00 → **confirmée** : MS5 appelle **MS2** (`POST /api/reservations`), et MS2 vérifie l'étudiant chez MS1.
3. Même salle de 15:00 à 17:00 → « Salle indisponible » : le **409** de MS2 est relayé par MS5.
4. Panne : `docker compose stop room-reservation-service`, réessayez → **503 « Microservice distant indisponible »**. Puis `docker compose start room-reservation-service`.

### Étape 5 : la communication asynchrone, RabbitMQ, et le MS partagé (critères 8 et 10), 2 min
1. RabbitMQ → **Exchanges** : `community.events` ; **Queues** : `notifications.queue` (1 consommateur).
2. `docker compose stop notification-service` → le nombre de consommateurs passe à 0.
3. Déconnexion, puis connexion en `amine.benali` → **rejoindre** le groupe de Roua → `notifications.queue` affiche **1 message Ready**. Montrez **Get messages** et le JSON de l'événement.
4. `docker compose start notification-service` → le message est consommé.
5. Reconnexion en Roua → la **cloche** affiche « Amine Ben Ali a rejoint votre groupe ». Le chemin complet est donc MS5 → RabbitMQ → MS7 (Node.js) → MongoDB → Gateway → front.

### Étape 6 : la documentation (critère 2), 1 min
http://localhost:8090/swagger-ui.html → **Study Community Service** :
1. Cliquez sur **Authorize** et collez la valeur de `$roua`.
2. Ouvrez `GET /api/community/groups` → **Try it out** → **200**. Montrez les schémas et les codes de retour.

### Étape 7 : la valeur ajoutée et Git (critères 3 et 5), 1 min
* https://hub.docker.com/u/rouaf : les images `campusfind-*`.
* Le déploiement cloud (GitHub Codespaces) : vos captures, ou une démonstration en direct avec `docker compose -f docker-compose.killercoda.yml up -d`.
* GitHub → onglet **Actions** → workflow « Study Community CI » en vert.
* **Monitoring Prometheus + Grafana** : http://localhost:3000 (admin / admin) → Dashboards → CampusFind → « CampusFind - Study Community & Gateway ». Faites quelques actions dans le front : les courbes de requêtes et de temps de réponse bougent. Refaites le test 401/403 : la courbe « Gateway : requêtes par code HTTP » l'affiche. Dans Prometheus (http://localhost:9090 → Status → Targets), les cibles `study-community-service` et `api-gateway` sont UP.
* `git log --author="Roua" --oneline | Measure-Object`, puis les branches et pull requests sur GitHub.

---

## 6. Questions probables et réponses courtes

| Question | Réponse |
|---|---|
| Comment ton service est-il trouvé ? | Il s'enregistre dans **Eureka** au démarrage (`spring-cloud-starter-netflix-eureka-client`). La Gateway et Feign demandent l'adresse à Eureka par le **nom** `study-community-service`. |
| À quoi sert `lb://` ? | La Gateway résout le nom dans Eureka puis répartit les appels entre les instances (Spring Cloud LoadBalancer, Round Robin). |
| Où le jeton est-il vérifié ? | Dans la **Gateway** (resource server OAuth2) : signature (clés JWKS de Keycloak), émetteur et expiration. Sans jeton : 401. Mauvais rôle : 403. MS5 transmet ensuite le **même jeton** à MS1 (`/api/users/me`) pour connaître l'id de l'étudiant. |
| Pourquoi ne pas faire confiance à `X-Student-Id` ? | N'importe qui pourrait l'envoyer. Avec un jeton, l'identité vient de Keycloak et MS1 (`ActorContext`). L'entête n'est utilisé qu'en mode démo, sans jeton. |
| Comment MS5 appelle-t-il MS1 alors que MS1 exige ADMIN ? | Pour lire le profil d'un autre étudiant, MS5 utilise un **jeton technique** obtenu en `client_credentials` (client `study-community-client`, rôle ADMIN), ajouté par `KeycloakFeignConfig`. |
| Que se passe-t-il si MS2 est arrêté ? | Feign lève une exception et `ApiErrors` la traduit : NotFound → 404, Conflict → 409, indisponible → **503**. La séance n'est pas enregistrée (transaction annulée). |
| Pourquoi RabbitMQ et pas un appel REST vers les notifications ? | Découplage : MS5 n'attend pas MS7. Si MS7 est arrêté, les messages restent dans la file durable et sont traités au redémarrage (démontré à l'étape 5). |
| Quel est le format des messages ? | JSON (`JacksonJsonMessageConverter`) : `eventId`, `sourceService`, `eventType`, `recipientIds` et `payload`. MS7 ignore les doublons grâce à `eventId` (collection `processed_events`). |
| Dans Docker, pourquoi pas `localhost` ? | Chaque conteneur a son propre `localhost`. On utilise le **nom du service** dans le réseau Compose, via des variables d'environnement qui ont priorité sur `application.properties`. |
| Pourquoi deux URL pour Keycloak ? | Le navigateur l'appelle sur `localhost:8180`, les conteneurs sur `keycloak:8180`. `KC_HOSTNAME` fixe l'émetteur à `http://localhost:8180` dans tous les jetons, et les services lisent les clés sur `keycloak:8180`. |
| Que fait `depends_on: condition: service_healthy` ? | Il attend que le `healthcheck` de PostgreSQL ou RabbitMQ réussisse avant de démarrer MS5. |
| Où sont les données ? | Dans des **volumes** nommés (`pg-data`, `mysql-data`, `mongo-data`) : elles survivent à `docker compose down`, mais pas à `down -v`. |
| Pourquoi Node.js pour le service partagé ? | Service orienté événements (consommateur RabbitMQ, I/O asynchrones) avec un stockage document (MongoDB) adapté aux notifications. Il montre l'hétérogénéité technologique : un service non-Java dans Eureka (`eureka-js-client`). |

### Préparer la « modification demandée »
Entraînez-vous sur un exemple typique : **ajouter un champ** `description` à `Matiere`.
1. Dans `domain/Matiere.java`, ajoutez le champ, le getter et le setter. Hibernate ajoutera la colonne (`ddl-auto=update`).
2. Dans `api/Requests.java`, ajoutez le champ à `MatiereCreate` et `MatiereUpdate`, avec la validation `@Size(max=500)`.
3. Dans `CommunityService`, recopiez la valeur à la création et à la modification.
4. Testez avec `.\mvnw.cmd spring-boot:run` et Swagger. Dans Docker : `mvnw clean install -DskipTests`, puis `docker compose up -d --build study-community-service`.

Variantes à savoir faire : une nouvelle règle métier (par exemple « capacité maximale 50 » → 400), un nouvel endpoint de recherche (`@GetMapping` + méthode du repository), ou un nouvel événement RabbitMQ.

---

## 7. Dépannage

| Symptôme | Solution |
|---|---|
| `port is already allocated` | § 4.1 (infra de développement, RabbitMQ Windows, IntelliJ) |
| `ADD failed: target/...jar` | § 4.2 |
| Front : boucle de connexion ou « Impossible de charger votre profil » | Keycloak ou MS1 encore en démarrage : attendez 1 min, puis F5 |
| 401 alors que vous êtes connecté | Jeton expiré (5 min) : rechargez la page. En PowerShell, redemandez `$roua` |
| MS1 : « Email déjà utilisé » | La base MySQL contient un ancien profil avec le même email : `docker compose down -v`, puis relancez |
| Gateway 503 juste après le démarrage | Attendez 30 s (le cache Eureka de la Gateway se met à jour) |
| Campus Issues : `maven:3.10-eclipse-temurin-21: not found` | Dans son Dockerfile, utilisez `maven:3.9-eclipse-temurin-21` et prévenez Wajdi |

---

## 8. Ce qui n'a pas pu être testé ici

Les fichiers Compose et le realm ont été validés (`docker compose config`, JSON). Le code Java modifié de MS5 (`ActorContext`, `UserProfileClient`, annotations OpenAPI) a été vérifié en syntaxe, mais **pas compilé** dans mon environnement. Avant la validation, lancez :
```powershell
cd Backend\study-community-service
.\mvnw.cmd clean verify
```
Répétez ensuite le scénario de la section 5 au moins une fois en entier.
