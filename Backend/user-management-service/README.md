# User Management Service

Microservice REST Spring Boot autonome pour gérer les utilisateurs. Ce projet se trouve dans son propre dossier, à côté du projet AutoLoc.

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

Dans un autre terminal PowerShell, depuis le dossier `user-management-service`, démarrez l'application :

1. Démarrez d'abord le serveur Eureka dans un terminal :

```powershell
.\mvnw.cmd -f .\eureka-server\pom.xml spring-boot:run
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
.\mvnw.cmd -f .\api-gateway\pom.xml spring-boot:run
```

La Gateway écoute sur `http://localhost:8082` et route `/api/users/**` vers le microservice via Eureka. Utilisez cette URL pour les requêtes Postman ; le service reste aussi accessible directement sur le port 8081 pour le diagnostic.

Configuration optionnelle par variables d'environnement : `SERVER_PORT`, `EUREKA_SERVER_URL` (par défaut `http://localhost:8761/eureka/`), `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI` et `KEYCLOAK_CLIENT_ID`.

## Modèle utilisateur

- `id` : identifiant numérique
- `firstName`, `lastName`, `pseudo`, `email`
- `passwordHash` : hash BCrypt, jamais renvoyé par l'API
- `profilePicture`, `bio`
- `role` : `STUDENT` ou `ADMIN`
- `status` : `ACTIVE`, `INACTIVE` ou `SUSPENDED`
- `createdAt`, `updatedAt`

Le statut est `ACTIVE` par défaut à la création. Keycloak authentifie les requêtes avec un jeton Bearer ; le microservice vérifie sa signature via le JWKS et son issuer. Les rôles `ADMIN` et `STUDENT` sont lus dans les claims Keycloak.

## API

Base URL via la Gateway : `http://localhost:8082/api/users`  
URL directe du service (diagnostic) : `http://localhost:8081/api/users`

| Méthode | Route | Description |
|---|---|---|
| `POST` | `/api/users` | Créer un utilisateur |
| `GET` | `/api/users` | Lister les utilisateurs |
| `GET` | `/api/users/{id}` | Lire un utilisateur |
| `GET` | `/api/users/search?email=...` | Rechercher par email |
| `PUT` | `/api/users/{id}` | Modifier un utilisateur |
| `DELETE` | `/api/users/{id}` | Supprimer un utilisateur |

Exemple de création :

```json
{
  "firstName": "Amira",
  "lastName": "Ben Ali",
  "pseudo": "amira",
  "email": "amira@example.com",
  "password": "unMotDePasseSolide",
  "profilePicture": null,
  "bio": "Etudiante",
  "role": "STUDENT",
  "status": "ACTIVE"
}
```

Sur `PUT`, les champs hors `password` sont requis. Si `password` est absent ou nul, le mot de passe existant est conservé. Les erreurs de validation retournent `400`, les ressources absentes `404` et les emails/pseudos déjà utilisés `409`.

Toutes les routes utilisateur nécessitent `Authorization: Bearer <access_token>` avec le rôle Keycloak `ADMIN`. `STUDENT` n'a pas accès au CRUD global ; une route de profil personnel devra être ajoutée avant d'autoriser un étudiant à lire ses propres données. Configure Postman en OAuth 2.0 Authorization Code avec PKCE, avec l'issuer `http://localhost:8180/realms/user-management` et le client `user-management-client`.

Keycloak gère l'authentification et l'émission des jetons. Le champ historique `passwordHash` reste utilisé par le CRUD local pour le moment ; il n'est pas utilisé pour vérifier les jetons ni pour ouvrir une session.

## Tests

```powershell
.\mvnw.cmd test
```
