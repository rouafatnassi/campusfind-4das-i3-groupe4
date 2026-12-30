# Communication avec User Management

Expression vérifie l'existence d'un utilisateur via Feign et Eureka avant de créer une publication, un commentaire, une réaction ou un signalement. L'appel utilise un jeton OAuth2 `client_credentials` Keycloak et l'endpoint interne ne retourne aucune donnée de profil.

## Configuration Keycloak

Dans le realm `user-management` :

1. Créer le rôle realm `EXPRESSION_SERVICE`.
2. Créer le client `expression-service`, activer l'authentification du client et les comptes de service.
3. Dans le compte de service de ce client, attribuer le rôle realm `EXPRESSION_SERVICE`.
4. Copier le secret du client dans `USER_MANAGEMENT_CLIENT_SECRET`.

Le service User Management doit utiliser le même realm Keycloak et Eureka. Il autorise `GET /api/users/internal/{id}` au rôle `EXPRESSION_SERVICE`; ses autres routes restent réservées aux administrateurs.

## Lancement local

Démarrer PostgreSQL, RabbitMQ, Keycloak, Eureka et User Management. Configurer la variable `USER_MANAGEMENT_CLIENT_SECRET` dans l'environnement de lancement d'Expression (par exemple dans la configuration IntelliJ), puis lancer le service sur le port `8084`.

## Lancement avec CampusFind

Le `docker-compose.yml` à la racine démarre Expression avec PostgreSQL, RabbitMQ, Keycloak, Eureka et User Management. Le client Keycloak `expression-service` et son rôle de service sont créés depuis l'export du realm.

Depuis la racine du dépôt, lancez toute la plateforme avec `docker compose up -d --build`, ou démarrez uniquement Expression et ses dépendances avec `docker compose up -d --build expression-service`.

Le `compose.yaml` de ce dossier reste disponible pour un lancement isolé ; il attend alors des services externes sur l'hôte et les variables de son fichier `.env.example`.
