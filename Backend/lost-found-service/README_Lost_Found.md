# Microservice Lost & Found --- CampusFind

## 1. Présentation

Le microservice **Lost & Found (MS3)** fait partie de la plateforme
CampusFind. Il permet aux utilisateurs du campus de publier et de
consulter des annonces concernant des objets perdus ou trouvés, ainsi
que d'échanger des messages à propos de ces annonces.

Il s'intègre dans une architecture composée de plusieurs microservices
indépendants. Il communique avec le microservice **User Management
(MS1)** pour récupérer les informations des utilisateurs et avec le
microservice **Notification & Messaging (MS7)** pour déclencher les
notifications liées aux nouvelles annonces.

## 2. Fonctionnalités

-   Créer une annonce de type `PERDU` ou `TROUVE`.
-   Consulter la liste des annonces.
-   Consulter les détails d'une annonce.
-   Modifier une annonce.
-   Supprimer une annonce.
-   Envoyer et consulter des messages associés à une annonce.
-   Récupérer les informations du publieur auprès de User Management.
-   Déclencher une notification lors de la création d'une annonce.
-   Empêcher l'envoi de nouveaux messages lorsqu'une annonce est marquée
    comme `RECUPERE`.

## 3. Technologies utilisées

  -----------------------------------------------------------------------
  Technologie                         Utilisation
  ----------------------------------- -----------------------------------
  Java 21                             Langage de développement

  Spring Boot                         Développement du microservice et de
                                      l'API REST

  Spring Data JPA                     Persistance et gestion des entités

  PostgreSQL                          Base de données relationnelle

  Spring Cloud Netflix Eureka         Enregistrement et découverte des
                                      microservices

  Spring Cloud Gateway                Routage des requêtes vers les
                                      microservices

  Spring Cloud OpenFeign              Communication synchrone entre MS3
                                      et MS1

  Spring AMQP                         Intégration de RabbitMQ avec Spring

  RabbitMQ                            Messagerie asynchrone entre MS3 et
                                      MS7

  Maven                               Gestion des dépendances et
                                      compilation

  Postman                             Tests des services REST
  -----------------------------------------------------------------------


## 5. Communications entre microservices

### 5.1 Communication synchrone avec User Management (OpenFeign)

Lorsqu'un utilisateur publie une annonce, Lost & Found doit associer
cette annonce à son publieur.

Le déroulement est le suivant :

1.  Le Front-End envoie une requête de création d'annonce à l'API
    Gateway.
2.  Le Gateway transmet la requête au microservice Lost & Found.
3.  Lost & Found récupère l'identifiant du publieur (`idPublieur`).
4.  Le client OpenFeign appelle User Management (MS1) pour récupérer les
    informations de cet utilisateur.
5.  Lost & Found renseigne le nom du publieur dans l'annonce.
6.  L'annonce est enregistrée dans la base de données PostgreSQL.

Cette communication est **synchrone** : Lost & Found attend la réponse
de MS1 avant de terminer le traitement de la création de l'annonce.

### 5.2 Communication asynchrone avec Notification & Messaging (RabbitMQ)

Après l'enregistrement d'une nouvelle annonce, Lost & Found déclenche un
événement destiné au microservice Notification & Messaging (MS7).

Le déroulement est le suivant :

1.  Lost & Found enregistre la nouvelle annonce dans PostgreSQL.
2.  Le composant `AnnonceProducer` publie un événement dans RabbitMQ.
3.  RabbitMQ place le message dans la file `annonceQueue`.
4.  Le Consumer du microservice Notification & Messaging (MS7) récupère
    le message.
5.  MS7 traite l'événement et déclenche le traitement de notification
    prévu par ses fonctionnalités.

Exemple de message publié :

``` text
Nouvelle annonce disponible : Sac perdu
```

Cette communication est **asynchrone** : MS3 publie le message sans
attendre que MS7 termine son traitement. RabbitMQ assure le transport du
message entre les deux microservices.

## 6. Modèle de données

### 6.1 Entité Annonce

  Attribut            Description
  ------------------- ---------------------------------------------------
  `idAnnonce`         Identifiant de l'annonce
  `titre`             Titre de l'annonce
  `description`       Description détaillée de l'objet
  `type`              Type de l'annonce : `PERDU` ou `TROUVE`
  `categorie`         Catégorie de l'objet
  `lieu`              Lieu où l'objet a été perdu ou trouvé
  `datePublication`   Date de publication
  `statut`            État actuel de l'annonce
  `idPublieur`        Identifiant de l'utilisateur qui publie l'annonce
  `nomPublieur`       Nom du publieur récupéré depuis User Management

**Valeurs des énumérations :**

-   `TypeAnnonce` : `PERDU`, `TROUVE`
-   `CategorieAnnonce` : `ELECTRONIQUE`, `DOCUMENTS`, `VETEMENTS`,
    `ACCESSOIRES`, `AUTRE`
-   `StatutAnnonce` : `NON_RECUPERE`, `EN_COURS`, `RECUPERE`

### 6.2 Entité Message

  Attribut          Description
  ----------------- -------------------------------------------
  `idMessage`       Identifiant du message
  `contenu`         Contenu du message
  `dateEnvoi`       Date d'envoi du message
  `nomExpediteur`   Nom de l'expéditeur
  `annonce`         Annonce à laquelle le message est associé

Les annonces de type `PERDU` et `TROUVE` peuvent recevoir des messages.
Lorsqu'une annonce passe au statut `RECUPERE`, l'envoi de nouveaux
messages est bloqué.

## 7. API REST

Les principales ressources exposées par le microservice sont :

-   `/api/annonces` : gestion des annonces.
-   `/api/messages` : gestion des messages.

Les opérations principales sont les suivantes :

  -----------------------------------------------------------------------
  Méthode HTTP            Endpoint                Description
  ----------------------- ----------------------- -----------------------
  `GET`                   `/api/annonces`         Récupérer les annonces

  `GET`                   `/api/annonces/{id}`    Récupérer une annonce
                                                  par son identifiant

  `POST`                  `/api/annonces`         Créer une annonce

  `PUT`                   `/api/annonces/{id}`    Modifier une annonce

  `DELETE`                `/api/annonces/{id}`    Supprimer une annonce

  `POST`                  `/api/messages`         Ajouter un message

  `GET`                   `/api/messages`         Consulter les messages
  -----------------------------------------------------------------------

Les chemins exacts sont définis dans les contrôleurs du projet et
peuvent être consultés dans la documentation Swagger.

## 8. Exemple de création d'une annonce

**Requête :** `POST /api/annonces`

``` json
{
  "titre": "Sac perdu",
  "description": "Sac noir perdu à la cafétéria",
  "type": "PERDU",
  "categorie": "ACCESSOIRES",
  "lieu": "Cafétéria ESPRIT",
  "statut": "NON_RECUPERE",
  "idPublieur": 1
}
```

Lors du traitement de cette requête, Lost & Found contacte User
Management pour récupérer les informations du publieur. Après
l'enregistrement de l'annonce, un événement est publié dans RabbitMQ à
destination de Notification & Messaging.

## 9. Configuration
 `application.properties`


``` properties
server.port=8083

spring.datasource.url=jdbc:postgresql://localhost:5432/lost_found_db
spring.datasource.username=postgres
spring.datasource.password=16102003

spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest

eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
eureka.instance.prefer-ip-address=true
```
## 10. Tests

Les tests fonctionnels peuvent être effectués avec Postman ou Swagger.

Scénarios principaux :

1.  Consulter les annonces avec `GET /api/annonces`.
2.  Créer une annonce avec un `idPublieur` valide.
3.  Vérifier que les informations du publieur sont récupérées depuis
    MS1.
4.  Vérifier que l'annonce est enregistrée dans PostgreSQL.
5.  Vérifier que l'événement est publié dans RabbitMQ et traité par MS7.
6.  Ajouter un message à une annonce non récupérée.
7.  Vérifier qu'un nouveau message est refusé lorsque l'annonce est au
    statut `RECUPERE`.

Pour tester la communication asynchrone, il est également possible de
vérifier la file `annonceQueue` depuis l'interface de gestion RabbitMQ.

## 11. Structure du projet

``` text
lost-found-service/
├── src/
│   ├── main/
│   │   ├── java/lostfoundservice/
│   │   │   ├── client/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── producer/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   └── resources/
│   │       └── application.properties
│   └── test/
├── pom.xml
└── README.md
```

## 12. Informations du microservice

-   **Projet :** CampusFind
-   **Microservice :** Lost & Found
-   **Identifiant dans l'architecture :** MS3
-   **Nom d'enregistrement Eureka :** `lost-found-service`
-   **Port local :** `8083`
-   **Base de données :** `lost_found_db`
-   **File RabbitMQ :** `annonceQueue`
