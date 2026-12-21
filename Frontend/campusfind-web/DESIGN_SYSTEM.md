# CampusFind — Design system commun

Ce document explique comment **toute l'équipe** utilise le même template dans le frontend Angular, pour que les
7 microservices forment une seule application cohérente.

Démo vivante de tous les composants : **http://localhost:4200/kit-ui**

---

## 1. L'idée : la signalétique du campus

Sur un campus, chaque bâtiment a sa couleur et ses panneaux. Dans CampusFind, **chaque service a sa couleur**, comme
une ligne de métro : on la retrouve dans le menu, les en-têtes, les onglets, les jauges et les badges.

| Service | Classe | Couleur |
|---|---|---|
| Mon compte (User Management) | `.ms1` | ardoise `#52607A` |
| Réservation d'espaces | `.ms2` | bleu `#2F6FEB` |
| Objets perdus et trouvés | `.ms3` | ambre `#E08A00` |
| Expression étudiante | `.ms4` | rose `#D63384` |
| Study Community | `.ms5` | vert `#0E9F6E` |
| Signalements campus | `.ms6` | rouge-orangé `#E0542E` |
| Notifications | `.ms7` | violet `#7B4BD8` |

Couleurs de la marque : **encre** `#13294B` (marine : logo, boutons principaux, titres) et **signal** `#FFC23C`
(jaune signalétique : focus clavier et points d'attention, à utiliser avec parcimonie).

Typographie : **Bricolage Grotesque** pour les titres, **Atkinson Hyperlegible** pour le texte (une police conçue
pour la lisibilité). Les deux sont installées avec npm (`@fontsource`), elles fonctionnent donc sans Internet.

---

## 2. Architecture : un dossier par microservice

```
Frontend/campusfind-web/src/
├── styles.scss                       importe UNIQUEMENT le thème (aucune section de service)
├── theme/campusfind-theme.scss       THÈME COMMUN : variables, boutons, cartes, formulaires, shell
└── app/
    ├── app.routes.ts                 une ligne loadChildren par service
    ├── core/                         COMMUN (à ne modifier qu'en accord avec l'équipe)
    │   ├── session.ts                étudiant connecté : id numérique User Management, garde /app
    │   ├── identite.interceptor.ts   ajoute X-Student-Id à tous les appels /api
    │   ├── annuaire.ts               noms réels des étudiants (lus chez User Management via Study Community)
    │   ├── erreurs.ts                affiche les erreurs du backend (message ou detail)
    │   ├── services.ts               REGISTRE DES SERVICES (nom, couleur, route, sous-menu)
    │   ├── format.ts                 noms et dates (nomAffiche, dateLongue, depuis…)
    │   └── ui.ts                     toasts et confirmations
    ├── components/                   COMMUN : app-modal, app-avatar, app-icone
    ├── layout/app-shell.ts           COMMUN : barre latérale, barre du haut, cloche
    ├── pages/                        COMMUN : accueil, connexion, kit-ui, tableau de bord
    └── features/                     UN DOSSIER PAR ÉQUIPE
        ├── study-community/          MS5 : pages/, components/, *.api.ts, *.models.ts, *.routes.ts, *.scss
        ├── room-reservation/         MS2
        ├── lost-found/               MS3
        └── notifications/            MS7 : cloche, page, widget du tableau de bord
```

---

## 3. Les trois règles

1. **Aucune couleur en dur.** Utilisez les variables : `var(--encre)`, `var(--service)`, `var(--bord)`, `var(--muet)`…
2. **Réutilisez les classes et composants** de la page `/kit-ui`. N'inventez pas un nouveau style de bouton ou de carte.
3. **Restez dans votre dossier** `features/<votre-service>/`. Hors de ce dossier, vous ne modifiez que **deux lignes** :
   `app.routes.ts` (votre `loadChildren`) et votre fiche dans `core/services.ts`. Résultat : pas de conflit Git entre équipes.

---

## 4. Intégrer votre microservice (pas à pas)

Exemple : l'équipe **Expression étudiante** (`ms4`).

**Étape 1 : créer votre dossier** `src/app/features/student-expression/` avec :
```
student-expression.routes.ts    vos routes
student-expression.api.ts       vos appels HTTP (via /api, donc via la Gateway)
student-expression.models.ts    vos interfaces TypeScript
student-expression.scss         vos styles (variables du thème uniquement)
publications.page.ts            vos pages
```

**Étape 2 : vos routes**, dans votre fichier `student-expression.routes.ts` :
```ts
import { Routes } from '@angular/router';
export default [
  { path: '', pathMatch: 'full', redirectTo: 'publications' },
  { path: 'publications', title: 'Publications · CampusFind',
    loadComponent: () => import('./publications.page').then(m => m.PublicationsPage) }
] satisfies Routes;
```

**Étape 3 : une ligne** dans `app.routes.ts`, dans les `children` de `app` :
```ts
{ path: 'expression', loadChildren: () => import('./features/student-expression/student-expression.routes') },
```

**Étape 4 : votre fiche** dans `core/services.ts` : `route: '/app/expression'`, `disponible: true`, `sousMenu`.
Le shell pose alors la classe `.ms4` sur vos pages : `var(--service)` prend la couleur de votre service.

**Étape 5 : l'identité de l'étudiant.** Ne lisez jamais `localStorage` vous-même :
```ts
private session = inject(Session);        // core/session.ts
const id = this.session.id();             // "1", "2"... (id numérique User Management)
```
L'entête `X-Student-Id` est ajouté automatiquement à vos appels `/api` par `core/identite.interceptor.ts`.
Pour afficher le nom d'un étudiant à partir de son id : `nomAffiche(id)` (`core/format.ts`). Le nom réel est lu
chez User Management et la page se met à jour toute seule dès qu'il arrive.

**Étape 6 : vos styles** dans `student-expression.scss`, chargé par chaque composant :
`styleUrl: './student-expression.scss'`.

**Étape 7 (facultatif) : un widget sur le tableau de bord.** Créez un composant dans votre dossier
(exemple : `features/study-community/components/apercu-communaute.ts`) et ajoutez sa balise dans
`pages/tableau-de-bord.page.ts`.

**Étape 8 : les notifications.** Votre backend publie un événement dans RabbitMQ (contrat du Notification Service :
`eventId`, `sourceService`, `eventType`, `occurredAt`, `recipientIds`, `payload`). La cloche l'affiche
automatiquement, à la couleur de votre service (champ `backend` de votre fiche dans `core/services.ts`).

---

## 5. Aide-mémoire des classes

| Besoin | Code |
|---|---|
| En-tête de page | `<div class="entete"><div><h1>Titre</h1><p>Explication</p></div><button>Action</button></div>` |
| Carte | `<div class="carte">…</div>` · aux couleurs du service : `class="carte service"` |
| Grille de cartes | `<div class="grille">…</div>` · deux colonnes : `class="deux"` |
| Bouton principal | `<button>Enregistrer</button>` (un seul par écran) |
| Autres boutons | `class="sec"` · `class="danger"` · `class="petit"` · `class="lien"` |
| Lien en forme de bouton | `<a class="bouton" routerLink="…">…</a>` |
| Champ de formulaire | `<label class="champ">Titre <input …></label>` |
| Case à cocher | `<label class="case"><input type="checkbox"> Libellé</label>` |
| Filtres | `<div class="barre-filtres">` + `<div class="segments"><button class="on">Tous</button></div>` |
| Onglets | `<div class="onglets"><button class="on">Onglet <span class="compteur">3</span></button></div>` |
| Tableau | `<div class="carte sans-marge"><table>…</table></div>` · actions : `<td class="actions-droite">` |
| Liste de personnes | `<div class="membre"><app-avatar [id]="id" /><div class="membre-info"><b>Nom</b><small>…</small></div></div>` |
| Badge de statut | `<span class="badge vert">Confirmée</span>` (vert, bleu, orange, rouge, violet, gris) |
| Jauge | `<div class="jauge-ligne"><div class="jauge"><span [style.width.%]="x"></span></div><small>6/10</small></div>` |
| État vide | `<div class="carte vide">Aucune annonce. Publiez la première.</div>` |
| Texte secondaire | `class="muet"` · aide sous un champ : `class="aide"` |

### Composants Angular
```html
<app-modal [ouvert]="ouvert()" titre="Nouvelle annonce" (fermer)="ouvert.set(false)"> … </app-modal>
<app-avatar [id]="etudiantId" [taille]="36" />
<app-icone nom="loupe" [taille]="20" />
```

### Notifications et confirmations
```ts
ui = inject(Ui);
this.ui.toast('Annonce publiée');                         // succès
this.ui.toast('Cette annonce est déjà clôturée.', 'ko');  // erreur
if (await this.ui.confirmer('Supprimer cette annonce ?', 'Supprimer')) { … }
```
Les erreurs renvoyées par le backend (`{ message }` ou `{ detail }`) s'affichent toutes seules grâce à `core/erreurs.ts` :
pas besoin de les gérer dans chaque page.

---

## 6. Règles d'écriture (UX)

* Les boutons disent exactement ce qu'ils font : « Publier l'annonce », pas « Valider ». La notification reprend
  le même verbe : « Annonce publiée ».
* Les phrases sont courtes, à la voix active, avec des verbes simples.
* Un message d'erreur explique ce qui s'est passé et comment corriger. Il ne s'excuse pas.
* Un écran vide invite à agir : « Aucune annonce. Publiez la première. »
* On parle à l'étudiant, avec ses mots : « Réserver une salle », pas « POST /reservations ».

---

## 7. Lancer le frontend

```powershell
cd Frontend\campusfind-web
npm install
npm start
```
Ouvrir http://localhost:4200. La Gateway doit tourner sur le port 8090.
