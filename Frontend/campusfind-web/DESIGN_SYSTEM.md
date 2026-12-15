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

## 2. Où sont les fichiers

```
Frontend/campusfind-web/
├── src/theme/campusfind-theme.scss   THÈME COMMUN : variables, boutons, cartes, formulaires, shell...
├── src/styles.scss                   importe le thème + une section par microservice
├── src/app/core/services.ts          REGISTRE DES SERVICES (nom, couleur, route, description)
├── src/app/core/ui.ts                notifications (toast) et confirmations
├── src/app/core/erreurs.ts           affiche automatiquement les erreurs du backend
├── src/app/layout/app-shell.ts       barre latérale + barre du haut (communes)
├── src/app/components/               app-modal, app-badge, app-avatar, app-icone
└── src/app/pages/
    ├── accueil.page.ts               landing page publique
    ├── connexion.page.ts             connexion
    ├── kit-ui.page.ts                démo des composants
    └── ...                           pages de chaque service
```

---

## 3. Les trois règles

1. **Aucune couleur en dur.** Utilisez les variables : `var(--encre)`, `var(--service)`, `var(--bord)`, `var(--muet)`…
2. **Réutilisez les classes et composants** de la page `/kit-ui`. N'inventez pas un nouveau style de bouton ou de carte.
3. **Déclarez votre service** dans `core/services.ts` : le menu, la landing page et la couleur de vos pages suivent
   automatiquement.

---

## 4. Intégrer votre microservice (pas à pas)

Exemple : l'équipe **Objets perdus et trouvés** (`ms3`).

**Étape 1 : créer vos pages** dans `src/app/pages/` (par exemple `annonces.page.ts`), en copiant la structure d'une
page existante (`matieres.page.ts` est un bon modèle de CRUD).

**Étape 2 : déclarer vos routes** dans `src/app/app.routes.ts`, dans les `children` de `app` :
```ts
{ path: 'objets-perdus', component: AnnoncesPage, title: 'Objets perdus · CampusFind' },
{ path: 'objets-perdus/:id', component: AnnoncePage, title: 'Annonce · CampusFind' },
```

**Étape 3 : mettre à jour votre ligne** dans `src/app/core/services.ts` :
```ts
{
  code: 'ms3', nom: 'Objets perdus et trouvés', icone: 'loupe',
  route: '/app/objets-perdus',          // préfixe de vos routes
  disponible: true,                     // retire la mention « bientôt »
  description: '...',
  sousMenu: [                           // facultatif
    { libelle: 'Annonces', route: '/app/objets-perdus' },
    { libelle: 'Mes déclarations', route: '/app/objets-perdus/miennes' }
  ]
}
```
Le shell pose alors la classe `.ms3` sur vos pages : `var(--service)` devient ambre partout.

**Étape 4 : appeler votre API à travers la Gateway** (port 8090). Le proxy `proxy.conf.json` envoie `/api/**` vers
la Gateway, et la Gateway route `/api/annonces/**` vers votre service :
```ts
this.http.get('/api/annonces')
```

**Étape 5 : si vous avez besoin de styles propres**, ajoutez une section à votre nom dans `src/styles.scss`, en
utilisant uniquement les variables du thème.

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
<app-badge [valeur]="annonce.statut" />        <!-- libellé français + couleur (core/labels.ts) -->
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
Les erreurs renvoyées par le backend (`{ status, message }`) s'affichent toutes seules grâce à `core/erreurs.ts` :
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
