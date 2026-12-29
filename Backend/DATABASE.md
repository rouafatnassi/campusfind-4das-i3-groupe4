# Base de données locale CampusFind

Tous les microservices relationnels utilisent le même serveur PostgreSQL local, lancé une seule fois depuis la racine du dépôt :

```powershell
docker compose -f .\Backend\compose.database.yaml up -d
docker compose -f .\Backend\compose.database.yaml ps
```

Le serveur écoute sur `localhost:5433`. Son volume Docker conserve les bases après l'arrêt du conteneur. Les bases et rôles propres à chaque microservice sont créés par `Backend/init-postgres-databases.sql` lors de la première initialisation du volume :

| Service | Base | Rôle |
|---|---|---|
| User Management | `usermanagement` | `usermanagement` |
| Study Community | `campusfind_community` | `community_app` |
| Student Expression | `campusfind_expression` | `expression_app` |
| Room Reservation | `reservation_db` | `reservation_app` |
| Lost & Found | `lost_found_db` | `lost_found_app` |
| Campus Issues | `issues_db` | `issues_app` |

Les services ont des valeurs locales de développement par défaut : il n'est pas nécessaire de recréer une base, un utilisateur ou de configurer les variables d'environnement à chaque lancement IntelliJ. Pour démarrer un service, lancer sa configuration IntelliJ après que PostgreSQL soit indiqué `healthy`.

Les mots de passe dans le script SQL et les fichiers de configuration sont réservés au développement local. Ne pas les utiliser en production. Le script d'initialisation ne s'exécute que lors de la création d'un volume PostgreSQL neuf.

Si un ancien conteneur PostgreSQL occupe déjà le port `5433`, arrêter ce conteneur avant de lancer celui-ci. Ne pas supprimer son volume (`docker compose down -v`) : il peut contenir des données existantes.
