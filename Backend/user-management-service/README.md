# User Management Service

Microservice REST Spring Boot pour gérer les utilisateurs. Eureka et l'API Gateway sont des projets Spring Boot indépendants, placés dans des dossiers frères (`eureka-server` et `api-gateway`) afin de refléter l'architecture du dépôt GitHub.

## Prérequis

- Java 17+
- MySQL Server 8 installé et démarré
- Le wrapper Maven fourni (`mvnw.cmd`), donc Maven n'a pas besoin d'être installé séparément

## Démarrage

Connectez-vous à MySQL avec un compte administrateur (par exemple avec MySQL Workbench ou `mysql -u root -p`) et préparez la base et l'utilisateur utilisés par défaut par le service :

```sql
CREATE DATABASE IF NOT EXISTS usermanagement
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'usermanagement'@'localhost'
    IDENTIFIED BY 'usermanagement_dev';
ALTER USER 'usermanagement'@'localhost'
    IDENTIFIED BY 'usermanagement_dev';
GRANT ALL PRIVILEGES ON usermanagement.* TO 'usermanagement'@'localhost';
```

Le compte et le mot de passe ci-dessus sont réservés au développement local. Démarrez aussi Keycloak 26.4.7 avec le realm `user-management`, le client `user-management-client` et les rôles realm `ADMIN` et `STUDENT`. Dans un terminal PowerShell ouvert dans le dossier Keycloak extrait, lancez-le sur le port 8180 :

```powershell
.\bin\kc.bat start-dev --http-port=8180
```

Dans des terminaux PowerShell distincts, depuis le dossier `user-management-service`, démarrez les composants :

1. Démarrez d'abord le serveur Eureka dans un terminal :

```powershell
.\mvnw.cmd -f ..\eureka-server\pom.xml spring-boot:run
```

Le tableau de bord Eureka est disponible sur `http://localhost:8761`. Il doit rester démarré pendant l'exécution des services.

2. Dans un nouveau terminal, démarrez le microservice utilisateur :

```powershell
.\mvnw.cmd spring-boot:run
```

Spring Boot crée ou met à jour les tables au démarrage. Le service écoute sur `http://localhost:8081`.
Il s'enregistre automatiquement dans Eureka sous le nom `USER-MANAGEMENT-SERVICE`.

3. Dans un autre terminal, démarrez l'API Gateway :

```powershell
.\mvnw.cmd -f ..\api-gateway\pom.xml spring-boot:run
```

La Gateway écoute sur `http://localhost:8082`, exige un jeton Bearer Keycloak valide, puis route les requêtes vers le microservice via Eureka. Le microservice valide également le jeton et applique les autorisations métier. Utilisez cette URL pour les requêtes Postman ; le service reste aussi accessible directement sur le port 8081 pour le diagnostic.

Configuration optionnelle par variables d'environnement : `SERVER_PORT`, `EUREKA_SERVER_URL` (par défaut `http://localhost:8761/eureka/`), `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI` et `KEYCLOAK_CLIENT_ID`.

## Modèle utilisateur

- `id` : identifiant numérique
- `firstName`, `lastName`, `pseudo`, `email`
- `keycloakId` : claim `sub` du jeton (les mots de passe sont gérés par Keycloak)
- `profilePicture`, `bio`
- `role` : `STUDENT` ou `ADMIN`
- `status` : `ACTIVE`, `INACTIVE` ou `SUSPENDED`
- `createdAt`, `updatedAt`

Keycloak authentifie les requêtes avec un jeton Bearer. La Gateway et le microservice vérifient indépendamment sa signature via le JWKS et son issuer. La Gateway exige un jeton valide pour les routes utilisateurs ; le microservice lit les rôles `ADMIN` et `STUDENT` dans les claims Keycloak et applique les autorisations métier.

## API

Base URL via la Gateway : `http://localhost:8082/api/users`  
URL directe du service (diagnostic) : `http://localhost:8081/api/users`

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/api/users` | Lister les utilisateurs |
| `GET` | `/api/users/{id}` | Lire un utilisateur |
| `GET` | `/api/users/search?email=...` | Rechercher par email |
| `PUT` | `/api/users/{id}` | Modifier un utilisateur |
| `DELETE` | `/api/users/{id}` | Désactiver un utilisateur |
| `GET` | `/api/users/me` | Lire son propre profil (`STUDENT` ou `ADMIN`) |
| `PUT` | `/api/users/me` | Modifier les champs autorisés de son propre profil |

Les comptes se créent dans Keycloak. Le profil local est créé au premier appel de `GET /api/users/me`, à partir des claims `sub`, `email`, `preferred_username`, `given_name` et `family_name`. L'email et le rôle viennent de Keycloak. `PUT /api/users/{id}` modifie le profil et le statut.

Toutes les routes exigent `Authorization: Bearer <access_token>`. `/api/users/me` accepte `STUDENT` et `ADMIN` ; les autres routes sont réservées à `ADMIN`. Un compte non `ACTIVE` reçoit `403` sur `/me`.

Si la table `users` date de l'ancienne version (données de test), supprimez-la avant de démarrer : `DROP TABLE users;`.

## Frontend CampusFind (MS1)

Le frontend Angular se trouve dans `campusfind-web`. La page **Mon compte** permet à un étudiant connecté de consulter et modifier son profil personnel. Les opérations d'administration restent réservées au rôle `ADMIN`.

Prérequis : Node.js 22.22.3+ (ou 24.15+) et npm. Pour le frontend CampusFind, utilisez la Gateway et le serveur Eureka du dépôt `campusfind-backend-local`. La Gateway autonome User Management décrite à l'étape 3 ci-dessus est différente : elle écoute sur `8082`, alors que le proxy du frontend cible `8090`.

Depuis le dossier `user-management-service`, démarrez la Gateway CampusFind dans un terminal séparé :

```powershell
Set-Location ..\campusfind-backend-local\Backend\api-gateway
.\mvnw.cmd spring-boot:run
```

Elle s'enregistre auprès d'Eureka et écoute sur `http://localhost:8090`. Démarrez aussi Eureka depuis `campusfind-backend-local\Backend\eureka-server` si aucun serveur n'écoute déjà sur `8761`. Après avoir démarré Keycloak, User Management et ces services :

```powershell
Set-Location .\campusfind-web
npm ci
npm start
```

Ouvrez `http://localhost:4200` et connectez-vous avec Keycloak. Configurez le client
`user-management-client` en client public avec le flux Authorization Code et PKCE (S256), l'URI de
redirection `http://localhost:4200/auth/callback` et l'origine Web `http://localhost:4200`. Le compte connecté
doit posséder le rôle realm `STUDENT` ou `ADMIN`. Le proxy Angular relaie
`/api/**` vers cette Gateway CampusFind sur le port 8090.

## Tests

```powershell
.\mvnw.cmd test
```
