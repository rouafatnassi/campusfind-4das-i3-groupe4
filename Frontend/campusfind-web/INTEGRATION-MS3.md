# Intégration MS3 — Lost & Found

Ce dossier contient le frontend complet du module MS3 adapté au projet `campusfind-web` fourni.

## Fichiers ajoutés

`src/app/features/lost-found/`
- `lost-found.models.ts` : interfaces TypeScript alignées sur les entités Annonce et Message.
- `lost-found.api.ts` : appels HTTP du MS3, séparés de `core/api.ts`.
- `annonces.page.ts` : recherche, filtres et cartes.
- `annonce-detail.page.ts` : détail et accès aux messages.
- `annonce-form.page.ts` : création et modification.
- `mes-declarations.page.ts` : annonces personnelles et messages reçus.
- `messages.page.ts` : conversation, ajout, modification et suppression.
- `lost-found.scss` : styles isolés au module.

## Seuls deux fichiers communs sont raccordés

1. `src/app/app.routes.ts` : imports et routes MS3 ajoutés dans les children de `/app`.
2. `src/app/core/services.ts` : seule la fiche `ms3` est mise à jour (`disponible: true`, nouvelle route et sous-menu).

Aucun changement dans `core/api.ts`, `main.ts`, `app-shell.ts`, le thème commun, ni les pages MS5.

## Routes ajoutées

- `/app/objets-perdus/annonces`
- `/app/objets-perdus/miennes`
- `/app/objets-perdus/publier`
- `/app/objets-perdus/:id`
- `/app/objets-perdus/:id/messages`

## API appelée

- `GET /api/annonces`
- `GET /api/annonces/{id}`
- `POST /api/annonces`
- `PUT /api/annonces/{id}`
- `DELETE /api/annonces/{id}`
- `GET /api/messages`
- `GET /api/messages/annonce/{idAnnonce}`
- `POST /api/messages/annonce/{idAnnonce}`
- `PUT /api/messages/{id}`
- `DELETE /api/messages/{id}`

Toutes les requêtes utilisent le proxy existant `/api` vers la Gateway `http://localhost:8090`.

## Points à configurer avant un test réel

### Identifiant numérique User Management

Le frontend commun fourni stocke actuellement `etudiant` sous forme de texte pour MS5. Le backend MS3 attend `Long idPublieur` et `Long idExpediteur`. Pour ne pas toucher au code des collègues, le module utilise une clé séparée :

```js
localStorage.setItem('campusfind-user-id', '1');
```

Remplacez `1` par l'ID numérique réel de l'utilisateur dans User Management. Cette ligne est uniquement une aide de test/développement ; en intégration finale, cette valeur doit être alimentée par la session authentifiée, et ne doit pas être considérée comme une preuve d'identité côté sécurité.

### Keycloak

Le ZIP fourni ne contient pas encore de gestion commune du token Keycloak : la connexion actuelle utilise `localStorage` et le guard de démonstration. Le MS3 étant protégé par Keycloak, les appels à l'API retourneront `401` tant que le token d'accès n'est pas ajouté aux requêtes HTTP par le mécanisme d'authentification commun. Je n'ai pas modifié ce mécanisme partagé pour ne pas impacter les autres équipes.

### Photos

L'entité `Annonce` et les endpoints backend communiqués ne contiennent pas de champ ni d'endpoint d'upload de photo. La page de publication propose donc un aperçu local, mais ne prétend pas enregistrer l'image. Pour une vraie persistance, il faudra ajouter le stockage et le champ photo côté backend.

### Mes déclarations

Le backend présenté ne fournit pas d'endpoint « mes annonces ». La page charge `GET /api/annonces`, puis filtre côté frontend avec `idPublieur`. Une API dédiée serait préférable pour les grands volumes et la sécurité.

## Lancement

Depuis `Frontend/campusfind-web` :

```powershell
npm install
npm start
```

Gateway : `http://localhost:8090`
Frontend : `http://localhost:4200`
