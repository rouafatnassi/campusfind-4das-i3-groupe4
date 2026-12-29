# Guide Docker CampusFind : ateliers « Dockerisation d'un MS » et « docker-compose »

Projet CampusFind · 4DAS · Groupe 4 · Roua Fatnassi · branche `feat/study-community`

## Périmètre

**Je dockerise :**
* **Study Community** (MS5, mon microservice)
* **Eureka Server**, **Config Server** et **API Gateway** (communs à l'équipe)
* **Notification Service** (MS7)
* le **frontend** Angular
* les outils dont ils ont besoin : PostgreSQL, RabbitMQ et MongoDB

**Je ne touche pas** à User Management (MS1), Room Reservation (MS2), Lost & Found (MS3) ni Campus Issues (MS6) : leurs propriétaires les dockerisent eux-mêmes. Ces services peuvent tourner en local sur le PC et s'enregistrer dans l'Eureka de Docker (§ 5.5).

## Correspondance avec les ateliers du cours

| Atelier du cours | Partie de ce guide |
|---|---|
| Dockerisation d'un MS, **Partie I** : Dockerfile, `mvn install`, `docker build`, `docker run` | § 2 |
| Dockerisation d'un MS, **Partie II** : Docker Hub, KillerCoda | § 3 |
| docker-compose, **Étape 1** : écrire `docker-compose.yml` | § 4 |
| docker-compose, **Étape 2** : lancer l'application multi-conteneurs | § 5 |
| docker-compose, **Étape 3** : realm Keycloak | § 6 |
| docker-compose, **Étape 4** : `build`, `push` et KillerCoda | § 7 |

Toutes les commandes sont écrites pour **PowerShell**, sauf celles de KillerCoda, qui est un terminal **Linux**.

Mon nom Docker Hub est **`rouaf`**.

---

## 0. Préparation

### 0.1 Nettoyer la première version (déjà copiée avec robocopy)
Dans IntelliJ, fermez la fenêtre **Refactoring Preview** avec **Cancel**.

Ensuite, dans PowerShell :
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"

# 1. Supprimer les Dockerfiles ajoutés dans les services des camarades
Remove-Item Backend\user-management-service\Dockerfile, Backend\room-reservation-service\Dockerfile, Backend\lost-found-service\Dockerfile -ErrorAction SilentlyContinue

# 2. Remettre le script SQL d'origine
git checkout -- docker/postgres-init/01-bases-equipe.sql
```
`Backend\campus-issues-service\Dockerfile` appartient à Wajdi et existait déjà : ne le supprimez pas.

### 0.2 Copier la nouvelle version
Extrayez `campusfind-docker-v2.zip` dans `C:\Users\Mega-Pc\Downloads\campusfind-docker-v2\`, puis :
```powershell
$src = "C:\Users\Mega-Pc\Downloads\campusfind-docker-v2\campusfind-4das-i3-groupe4"
$dst = "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
robocopy $src $dst /E /NFL /NDL /NP
cd $dst
git status
```
`git status` doit afficher **uniquement** ces fichiers :

| Fichier | Statut | Rôle |
|---|---|---|
| `Backend/study-community-service/Dockerfile` | nouveau | Image de MS5 |
| `Backend/eureka-server/Dockerfile` | nouveau | Image d'Eureka |
| `Backend/config-server/Dockerfile`, `mvnw`, `mvnw.cmd`, `.mvn/` | nouveau | Image de Config Server, plus le Maven Wrapper qui lui manquait |
| `Backend/api-gateway/Dockerfile` | nouveau | Image de la Gateway |
| `Backend/notification-messaging-service/Dockerfile`, `.dockerignore` | nouveau | Image du Notification Service (Node.js) |
| `Frontend/campusfind-web/Dockerfile`, `nginx.conf`, `.dockerignore` | nouveau | Image du frontend (Angular compilé, servi par Nginx) |
| `docker-compose.yml` | nouveau | Application multi-conteneurs |
| `docker-compose.killercoda.yml` | nouveau | Le même fichier sans les lignes `build`, pour KillerCoda |
| `.env.example` | nouveau | Modèle du fichier `.env` |
| `docker-compose.infra.yml` | modifié | Keycloak : 2 lignes `KC_HOSTNAME` (voir § 5.5) |
| `Documentation/Technical/GUIDE_DOCKER_CAMPUSFIND.md` | nouveau | Ce guide |

Si `git status` affiche aussi des fichiers modifiés de `campus-issues-service`, ils ne viennent pas de ces copies : ne les ajoutez pas à votre commit.

### 0.3 Créer le fichier `.env` et se connecter à Docker Hub
Ouvrez Docker Desktop et attendez « Engine running ». Ensuite :
```powershell
docker version
Set-Content .env "DOCKER_USER=rouaf"
docker login -u rouaf
```
`docker login` doit répondre `Login Succeeded`. Le fichier `.env` n'est pas envoyé sur GitHub : il est dans `.gitignore`.

---

## 1. Le principe

* Une **image** est le modèle : le `.jar` (ou l'application Node ou Angular) plus son environnement d'exécution.
* Un **conteneur** est une instance de cette image qui tourne.
* Le **Dockerfile** est la recette qui fabrique l'image.

**Règle importante :** un conteneur a son propre `localhost`.
* **Entre deux conteneurs**, on remplace `localhost` par le **nom du service** (`eureka-server`, `postgres`, `rabbitmq`).
* **D'un conteneur vers votre PC**, on utilise `host.docker.internal`.

On fait ce remplacement avec des **variables d'environnement**, sans modifier `application.properties`. Le projet continue donc de fonctionner sans Docker.

---

## 2. Atelier 1, Partie I : dockeriser Study Community (MS5)

### 2.a Le Dockerfile
Le fichier `Backend\study-community-service\Dockerfile` suit le modèle de l'atelier :
```dockerfile
FROM eclipse-temurin:21
EXPOSE 8085
ADD target/study-community-service-0.0.1-SNAPSHOT.jar study-community-service.jar
ENTRYPOINT ["java", "-jar", "study-community-service.jar"]
```

| Instruction | Rôle | Valeur dans notre projet |
|---|---|---|
| `FROM` | Image de départ (Java) | `eclipse-temurin:21`, car le `pom.xml` est en Java 21 (l'énoncé utilise 17) |
| `EXPOSE` | Port de l'application dans le conteneur | `8085` = `server.port` de MS5 |
| `ADD` | Copie le jar de `target/` dans l'image | Nom du jar = `artifactId-version` du `pom.xml` |
| `ENTRYPOINT` | Commande exécutée au démarrage | `java -jar` |

Les autres Dockerfiles suivent le même modèle :

| Service | FROM | EXPOSE |
|---|---|---|
| eureka-server | `eclipse-temurin:21` | 8761 |
| config-server | `eclipse-temurin:17` (Java 17 dans son `pom.xml`) | 8888 |
| api-gateway | `eclipse-temurin:21` | 8090 |

### 2.b Générer le .jar (`mvn clean install`)
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4\Backend\study-community-service"
.\mvnw.cmd clean install -DskipTests
dir target\*.jar
```
Le résultat attendu est `BUILD SUCCESS`, avec le fichier `target\study-community-service-0.0.1-SNAPSHOT.jar`. `-DskipTests` saute les tests pendant la création du livrable ; ils se lancent à part avec `.\mvnw.cmd test`.

**Avec IntelliJ**, comme dans l'énoncé : onglet **Maven → study-community-service → Lifecycle**, puis **clean** et **install**.

### 2.c Créer l'image
```powershell
docker build -t study-community-service .
docker images
```
Le point final désigne le Dockerfile du dossier courant. L'image apparaît aussi dans **Docker Desktop → Images → Local**.

**Avec IntelliJ :**
1. **Run → Edit Configurations → + → Docker → Dockerfile**.
2. Image tag : `study-community-service`.
3. Décochez **Run built image**.

### 2.d Lancer le conteneur (`docker run`)
MS5 a besoin de PostgreSQL. Pour ce premier test, le conteneur utilise **le PostgreSQL de votre PC** (port 5433), grâce à `host.docker.internal` :
```powershell
docker run -d -p 8095:8085 --name studyCommunityContainer `
  -e COMMUNITY_DB_URL="jdbc:postgresql://host.docker.internal:5433/campusfind_community" `
  -e COMMUNITY_DB_USER="community_app" `
  -e COMMUNITY_DB_PASSWORD="VOTRE_MOT_DE_PASSE_COMMUNITY_APP" `
  -e SPRING_RABBITMQ_HOST="host.docker.internal" `
  -e EUREKA_CLIENT_SERVICEURL_DEFAULTZONE="http://host.docker.internal:8761/eureka/" `
  study-community-service
```

| Élément | Signification |
|---|---|
| `-p 8095:8085` | Port 8095 du PC → port 8085 du conteneur (dans l'énoncé : `-p 8083:8080`) |
| `--name studyCommunityContainer` | Nom du conteneur |
| `-e NOM=valeur` | Remplace la valeur de `application.properties` (ici, `localhost` → votre PC) |
| `-d` | Lance le conteneur en arrière-plan |
| `` ` `` en fin de ligne | Continue la commande à la ligne suivante, en PowerShell |

Suivez le démarrage, puis faites Ctrl+C quand vous voyez `Started StudyCommunityServiceApplication` :
```powershell
docker logs -f studyCommunityContainer
```

**Tester :**
* http://localhost:8095/actuator/health : `UP`. `rabbit` peut être `DOWN` si RabbitMQ n'est pas lancé sur le PC.
* http://localhost:8095/api/community/subjects : la liste des matières.
* http://localhost:8095/swagger-ui.html : toutes les ressources REST.

**Avec Docker Desktop :** **Images → study-community-service → Run (▷) → Optional settings**. Saisissez le nom, le port et les mêmes variables d'environnement.

**Supprimer ce conteneur de test** avant de passer à la suite :
```powershell
docker stop studyCommunityContainer
docker rm studyCommunityContainer
```

---

## 3. Atelier 1, Partie II : Docker Hub et KillerCoda

### 3.a Taguer puis pousser l'image
```powershell
docker login -u rouaf
docker tag study-community-service rouaf/study-community-service:1.0
docker push rouaf/study-community-service:1.0
```
Le format est `<username>/<repository_name>:<tag>`. Vérifiez sur https://hub.docker.com : le dépôt `rouaf/study-community-service`, tag `1.0`, doit apparaître.

### 3.b Lancer l'image dans le cloud (KillerCoda)
1. Ouvrez https://killercoda.com → **Playgrounds → Ubuntu**. Une session dure 1 h.
2. Téléchargez l'image :
   ```bash
   docker pull rouaf/study-community-service:1.0
   docker images
   ```
3. MS5 a besoin de PostgreSQL. On en lance un, puis MS5, dans un même **réseau Docker** :
   ```bash
   docker network create campusnet

   docker run -d --name pg --network campusnet \
     -e POSTGRES_DB=campusfind_community -e POSTGRES_USER=community_app -e POSTGRES_PASSWORD=community_app \
     postgres:17

   docker run -d -p 8085:8085 --name study1 --network campusnet \
     -e COMMUNITY_DB_URL=jdbc:postgresql://pg:5432/campusfind_community \
     -e COMMUNITY_DB_USER=community_app -e COMMUNITY_DB_PASSWORD=community_app \
     rouaf/study-community-service:1.0
   ```
   Dans ce réseau, le conteneur PostgreSQL s'appelle `pg` : c'est pour ça que l'URL contient `pg:5432`.
4. Vérifiez que tout tourne :
   ```bash
   docker ps
   docker logs -f study1          # Ctrl+C apres "Started StudyCommunityServiceApplication"
   ```
   Si `study1` s'arrête (PostgreSQL encore en démarrage), relancez-le : `docker start study1`.
5. Testez dans le terminal (`localhost` désigne la machine KillerCoda) :
   ```bash
   curl -X POST http://localhost:8085/api/community/subjects \
     -H "Content-Type: application/json" -H "X-Student-Id: 1" \
     -d '{"code":"JAVA","nom":"Programmation Java","niveau":"4DAS"}'
   curl http://localhost:8085/api/community/subjects
   ```
6. Testez dans le navigateur : menu en haut à droite → **Traffic / Ports** → Custom port **8085** → **Access**. Ajoutez `/api/community/subjects` ou `/swagger-ui.html` à l'adresse.

---

## 4. Atelier 2, Étape 1 : le script `docker-compose.yml`

Le fichier `docker-compose.yml`, à la racine du projet, décrit 9 conteneurs :

| Service | Image | Port sur le PC |
|---|---|---|
| `postgres` | `postgres:17` | **5434** (5433 est pris par votre PostgreSQL local) |
| `rabbitmq` | `rabbitmq:4-management` | 5672 et **15672** (interface web) |
| `mongo` | `mongo:8` | 27017 |
| `eureka-server` | `rouaf/campusfind-eureka-server:1.0` | **8761** |
| `config-server` | `rouaf/campusfind-config-server:1.0` | 8888 |
| `api-gateway` | `rouaf/campusfind-api-gateway:1.0` | **8090** |
| `study-community-service` | `rouaf/campusfind-study-community:1.0` | 8085 |
| `notification-service` | `rouaf/campusfind-notification:1.0` | 8087 |
| `frontend` | `rouaf/campusfind-web:1.0` | **4200** |

Chaque service utilise les mots-clés expliqués dans l'énoncé :
```yaml
  study-community-service:
    build: ./Backend/study-community-service              # dossier qui contient le Dockerfile
    image: ${DOCKER_USER}/campusfind-study-community:1.0   # nom de l'image (DOCKER_USER est lu dans .env)
    container_name: cf-study-community
    ports:
      - "8085:8085"
    depends_on:                                           # ordre de demarrage
      postgres:
        condition: service_healthy                        # attend que PostgreSQL reponde
      rabbitmq:
        condition: service_healthy
      eureka-server:
        condition: service_started
    environment:                                          # localhost -> nom du service
      - COMMUNITY_DB_URL=jdbc:postgresql://postgres:5432/campusfind_community
      - EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/
      - SPRING_RABBITMQ_HOST=rabbitmq
```

**« Changer localhost par le nom du serveur de découverte » (énoncé).** L'énoncé modifie `application.properties`. Nous utilisons à la place la variable de l'exemple de l'énoncé, `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/`. Spring Boot la lit **en priorité** sur `application.properties` : le fichier garde `localhost`, et `mvnw spring-boot:run` continue de fonctionner sans Docker.

| Service | Ce qui remplace `localhost` |
|---|---|
| study-community | `COMMUNITY_DB_URL` → `postgres:5432` ; `SPRING_RABBITMQ_HOST` → `rabbitmq` ; Eureka → `eureka-server` ; Keycloak → `host.docker.internal:8180` |
| api-gateway | Eureka → `eureka-server` |
| notification (Node) | `MONGO_URL` → `mongo:27017` ; `RABBITMQ_URL` → `rabbitmq:5672` ; `EUREKA_HOST=eureka-server` ; `INSTANCE_HOST=notification-service` (nom utilisé par la Gateway) |
| frontend | `nginx.conf` : `/api` et `/uploads` → `http://api-gateway:8090` (remplace `proxy.conf.json` de `ng serve`) |

Les autres Dockerfiles :
* **Notification Service** (`node:20-alpine`) : `npm ci`, puis `node src/server.js`.
* **Frontend** : construit en deux étapes.
  1. `node:20-alpine` compile Angular (`ng build`).
  2. `nginx:alpine` sert les pages compilées et transmet `/api` à la Gateway.

---

## 5. Atelier 2, Étape 2 : lancer l'application multi-conteneurs

### 5.1 Libérer les ports
Fermez tous les terminaux `mvnw spring-boot:run`, `npm start` et `ng serve` (Ctrl+C). Ensuite :
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
docker compose -f docker-compose.infra.yml down
```
Arrêtez aussi le **RabbitMQ installé sur Windows**, qui occupe les ports 5672 et 15672. Dans un PowerShell **administrateur** :
```powershell
net stop RabbitMQ
```
Pour le relancer plus tard : `net start RabbitMQ`.

Vérifiez qu'aucun port n'est encore pris. La commande ne doit rien afficher :
```powershell
Get-NetTCPConnection -State Listen -LocalPort 5434,5672,15672,27017,8761,8888,8090,8085,8087,4200 -ErrorAction SilentlyContinue |
  Select-Object LocalPort, OwningProcess
```

### 5.2 Générer les .jar des 4 services Spring
L'énoncé fait `mvn clean install` avant `docker compose`. Cette boucle le fait pour les 4 services :
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4\Backend"
foreach ($s in "eureka-server","config-server","api-gateway","study-community-service") {
  Write-Host "===== $s =====" -ForegroundColor Cyan
  Push-Location $s
  .\mvnw.cmd clean install -DskipTests
  if ($LASTEXITCODE -ne 0) { Pop-Location; throw "Echec du build de $s" }
  Pop-Location
}
Get-ChildItem */target/*-0.0.1-SNAPSHOT.jar | Select-Object Name
cd ..
```
La liste finale doit contenir **4 jar** : eureka-server, config-server, api-gateway et study-community-service. Le Notification Service et le frontend n'ont pas besoin de cette étape, car leur Dockerfile compile lui-même.

### 5.3 Lancer
Depuis la racine du projet, où se trouve `docker-compose.yml` :
```powershell
docker compose up -d --build
```
* `--build` exécute d'abord les Dockerfiles (NB de l'énoncé).
* Sans `-d`, les logs de tous les conteneurs s'affichent directement, comme sur la capture de l'énoncé.
* Le premier lancement télécharge les images de base : comptez quelques minutes.

```powershell
docker compose ps
docker compose logs -f study-community-service      # Ctrl+C pour quitter l'affichage
```
Les 9 conteneurs doivent être `running`. Les images `rouaf/campusfind-...` apparaissent dans **Docker Desktop → Images**.

### 5.4 Vérifier
| Lien | Résultat attendu |
|---|---|
| http://localhost:8761 | Eureka : **STUDY-COMMUNITY-SERVICE**, **NOTIFICATION-SERVICE**, **API-GATEWAY** |
| http://localhost:8090/actuator/gateway/routes | Les routes de la Gateway |
| http://localhost:8090/api/community/subjects | MS5 appelé **à travers la Gateway** (JSON) |
| http://localhost:8090/swagger-ui.html | Swagger (choisir « Study Community Service ») |
| http://localhost:15672 | RabbitMQ (guest / guest) : `community.events` et `notifications.queue` (1 consommateur) |
| http://localhost:4200 | Page d'accueil CampusFind |

Test CRUD **et** RabbitMQ à travers la Gateway :
```powershell
$h = @{ "X-Student-Id" = "1" }
Invoke-RestMethod -Method Post -Uri "http://localhost:8090/api/community/subjects" -Headers $h -ContentType "application/json" `
  -Body '{"code":"JAVA","nom":"Programmation Java","niveau":"4DAS"}'
$g = Invoke-RestMethod -Method Post -Uri "http://localhost:8090/api/community/groups" -Headers $h -ContentType "application/json" `
  -Body '{"matiereId":1,"nom":"Java & Spring Boot","description":"Revisions","capaciteMax":10,"visibilite":"PUBLIC"}'
Invoke-RestMethod -Method Post -Uri "http://localhost:8090/api/community/groups/$($g.groupe.id)/join" -Headers @{ "X-Student-Id" = "2" }
Invoke-RestMethod -Uri "http://localhost:8090/api/notifications/me" -Headers $h
```
La dernière commande doit renvoyer la notification « … a rejoint votre groupe ». Le chemin complet est donc : MS5 → RabbitMQ → Notification Service → MongoDB → Gateway.

Le nom affiché sera « Étudiant n°2 », car User Management ne tourne pas encore : voir le § 5.5.

### 5.5 Connexion au frontend : brancher User Management (local)
La page de connexion vérifie l'identifiant chez **User Management** (MS1). MS1 n'est pas dans votre docker-compose, car Ahmed le dockerise de son côté. Pour la démo, lancez-le **en local**, avec Keycloak et MySQL. Il s'enregistre alors dans l'Eureka de Docker.

**1.** Démarrez seulement Keycloak et MySQL (le fichier `docker-compose.infra.yml` a déjà été copié) :
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
docker compose -f docker-compose.infra.yml up -d keycloak mysql
```
Les 2 lignes `KC_HOSTNAME` ajoutées dans ce fichier font que tous les jetons portent l'émetteur `http://localhost:8180`. Sans elles, le jeton demandé par le conteneur MS5 (via `host.docker.internal`) serait refusé par MS1.

**2.** Lancez MS1 en local. Les deux variables lui font annoncer à Eureka une adresse joignable depuis les conteneurs :
```powershell
cd Backend\user-management-service
$env:EUREKA_INSTANCE_HOSTNAME = "host.docker.internal"
$env:EUREKA_INSTANCE_PREFER_IP_ADDRESS = "false"
.\mvnw.cmd spring-boot:run
```

**3.** Vérifiez que **USER-MANAGEMENT-SERVICE** apparaît dans http://localhost:8761. S'il n'y a encore aucun étudiant, créez-les (GUIDE_INTEGRATION_CAMPUSFIND.md, § 7.1). Connectez-vous ensuite sur http://localhost:4200 avec l'identifiant **1**.

La même méthode vaut pour MS2 ou MS3 si vous voulez les voir dans la démo : lancez-les en local avec ces deux mêmes variables.

### 5.6 Commandes utiles
```powershell
docker compose ps
docker compose logs -f api-gateway
docker compose restart study-community-service
docker compose stop          # arreter sans rien supprimer
docker compose down          # supprimer les conteneurs (les donnees restent dans les volumes)
docker compose down -v       # ... et supprimer les donnees (bases neuves)
```
**Après une modification du code de MS5 :**
```powershell
cd Backend\study-community-service; .\mvnw.cmd clean install -DskipTests; cd ..\..
docker compose up -d --build study-community-service
```

---

## 6. Atelier 2, Étape 3 : le realm Keycloak

L'énoncé exporte son realm, puis l'importe dans le Keycloak de Docker. Dans notre projet, le realm est **déjà exporté**, dans `Documentation/Technical/keycloak/user-management-realm.json`. Il contient :
* les rôles `ADMIN` et `STUDENT` ;
* le client `study-community-client`, avec le rôle `ADMIN`.

Le Keycloak de `docker-compose.infra.yml` **l'importe automatiquement** au démarrage, grâce à ces lignes :
```yaml
    command: start-dev --http-port=8180 --import-realm
    volumes:
      - ./Documentation/Technical/keycloak:/opt/keycloak/data/import:ro
```

**Vérifier :** http://localhost:8180 → admin / admin → realm `user-management` → **Clients** → `study-community-client`.

**Méthode de l'énoncé**, si vous avez un realm modifié dans un Keycloak installé sur le PC :
1. Arrêtez ce Keycloak (Ctrl+C).
2. Dans son dossier `bin` : `.\kc.bat export --realm user-management --file user-management-realm.json`.
3. Sur http://localhost:8180 : **Create realm → Browse** → choisissez le fichier JSON → **Create**.

---

## 7. Atelier 2, Étape 4 : Docker Hub et KillerCoda

### 7.1 Construire et pousser toutes les images
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
docker login -u rouaf
docker compose build
docker compose push
```
`docker compose push` envoie les 6 images du projet :
* `rouaf/campusfind-eureka-server`
* `rouaf/campusfind-config-server`
* `rouaf/campusfind-api-gateway`
* `rouaf/campusfind-study-community`
* `rouaf/campusfind-notification`
* `rouaf/campusfind-web`

Les images officielles (postgres, rabbitmq, mongo) affichent `Skipped`, comme `docker-mysql` dans l'énoncé. Le push peut être long. Vérifiez ensuite sur https://hub.docker.com.

### 7.2 Lancer l'application sur KillerCoda
1. Ouvrez https://killercoda.com → **Playgrounds → Ubuntu**.
2. Créez le fichier docker-compose :
   ```bash
   mkdir campusfind && cd campusfind
   vi docker-compose.yml
   ```
   Appuyez sur **i**, puis collez le contenu de **`docker-compose.killercoda.yml`** avec **Ctrl+Shift+V**. Appuyez sur **Esc**, tapez `:wq`, puis Entrée.

   Ce fichier est `docker-compose.yml` **sans les lignes `build`**. Dans le cloud, on ne construit pas les images : on les télécharge.
3. Vérifiez le fichier, puis lancez :
   ```bash
   grep -c build docker-compose.yml        # doit afficher 0
   export DOCKER_USER=rouaf
   docker compose up -d
   docker ps
   ```
4. Testez : menu en haut à droite → **Traffic / Ports** → Custom port, puis **Access** :
   * **8761** → page Eureka : STUDY-COMMUNITY-SERVICE, NOTIFICATION-SERVICE et API-GATEWAY sont enregistrés **dans le cloud** ;
   * **8090** → ajoutez `/api/community/subjects` ;
   * **4200** → le frontend (page d'accueil) ;
   * **15672** → RabbitMQ.

   Dans le terminal :
   ```bash
   curl -X POST http://localhost:8090/api/community/subjects -H "Content-Type: application/json" -H "X-Student-Id: 1" \
     -d '{"code":"JAVA","nom":"Programmation Java","niveau":"4DAS"}'
   curl http://localhost:8090/api/community/subjects
   ```

---

## 8. Dépannage

| Symptôme | Cause | Solution |
|---|---|---|
| `port is already allocated` | Un service local, ou l'infra de développement, utilise ce port | § 5.1 : `net stop RabbitMQ`, `docker compose -f docker-compose.infra.yml down`, fermer les terminaux |
| `ADD failed: ... target/xxx.jar: no such file` | Le jar n'a pas été généré | § 5.2 |
| Conteneur `Restarting` | Erreur au démarrage | `docker compose logs <service>` : lire la première ligne `Caused by` |
| Gateway : 503 sur `/api/...` | Service pas encore enregistré dans Eureka | Attendre 30 s, puis vérifier http://localhost:8761 |
| Connexion : « User Management ou Keycloak indisponible » | MS1 n'est pas lancé, ou n'est pas dans Eureka | § 5.5 |
| Connexion : « User Management refuse l'accès » | Keycloak démarré sans les lignes `KC_HOSTNAME` | `docker compose -f docker-compose.infra.yml up -d --force-recreate keycloak` |
| `push` : `denied: requested access to the resource is denied` | Pas connecté, ou `.env` incorrect | `docker login -u rouaf` ; `Get-Content .env` doit afficher `DOCKER_USER=rouaf` |

---

## 9. Envoyer le travail sur GitHub
```powershell
cd "C:\4eme Esprit DAS\PI_MicroService\campusfind-4das-i3-groupe4"
git add Backend/study-community-service/Dockerfile Backend/eureka-server/Dockerfile Backend/api-gateway/Dockerfile `
        Backend/config-server/Dockerfile Backend/config-server/mvnw Backend/config-server/mvnw.cmd Backend/config-server/.mvn `
        Backend/notification-messaging-service/Dockerfile Backend/notification-messaging-service/.dockerignore `
        Frontend/campusfind-web/Dockerfile Frontend/campusfind-web/nginx.conf Frontend/campusfind-web/.dockerignore `
        docker-compose.yml docker-compose.killercoda.yml docker-compose.infra.yml .env.example `
        Documentation/Technical/GUIDE_DOCKER_CAMPUSFIND.md
git status
git commit -m "feat(docker): dockerisation Study Community, Eureka, Config Server, Gateway, Notification et frontend"
git push origin feat/study-community
```
