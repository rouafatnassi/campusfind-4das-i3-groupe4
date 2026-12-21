import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Ui } from '../core/ui';
import { SERVICES } from '../core/services';
import { Modal } from '../components/modal';
import { Avatar } from '../components/avatar';
import { Icone } from '../components/icone';

/**
 * Kit UI de l'equipe CampusFind : chaque composant du theme avec le code a copier.
 * Theme : src/theme/campusfind-theme.scss  -  Documentation : DESIGN_SYSTEM.md
 */
@Component({
  selector: 'app-kit-ui',
  imports: [FormsModule, RouterLink, Modal, Avatar, Icone],
  template: `
    <header class="kit-tete">
      <div class="kit-conteneur kit-tete-int">
        <a routerLink="/" class="logo"><span class="logo-icone"></span> CampusFind</a>
        <span class="muet">Kit UI de l'équipe</span>
      </div>
    </header>

    <main class="kit-conteneur">
      <div class="entete">
        <div>
          <h1>Kit UI CampusFind</h1>
          <p>Les composants communs à tous les microservices. Copiez le code ci-dessous, n'écrivez pas de nouveau style.
            Le thème se trouve dans <code>src/theme/campusfind-theme.scss</code>.</p>
        </div>
      </div>

      <!-- REGLES -->
      <section class="carte">
        <h2>Les trois règles</h2>
        <ol class="regles">
          <li>Aucune couleur en dur : utilisez les variables <code>var(--encre)</code>, <code>var(--service)</code>, <code>var(--bord)</code>…</li>
          <li>Réutilisez les classes de cette page (<code>carte</code>, <code>badge</code>, <code>champ</code>…) et les composants communs
            <code>app-modal</code>, <code>app-avatar</code>, <code>app-icone</code> (dossier <code>components/</code>).</li>
          <li>Travaillez uniquement dans <code>features/&lt;votre-service&gt;/</code> (pages, API, routes, SCSS), puis branchez-le en une ligne :
            <code>loadChildren</code> dans <code>app.routes.ts</code> et votre fiche dans <code>core/services.ts</code>.</li>
        </ol>
      </section>

      <!-- COULEURS -->
      <section class="carte">
        <h2>Couleurs</h2>
        <h3>Marque et neutres</h3>
        <div class="nuancier">
          @for (c of couleurs; track c.var) {
            <div class="nuance"><span [style.background]="'var(' + c.var + ')'"></span><b>{{ c.nom }}</b><code>{{ c.var }}</code></div>
          }
        </div>
        <h3>Une couleur par service</h3>
        <div class="nuancier">
          @for (s of services; track s.code) {
            <div [class]="'nuance ' + s.code"><span style="background: var(--service)"></span><b>{{ s.nom }}</b><code>.{{ s.code }}</code></div>
          }
        </div>
        <p class="aide">Dans l'application, la classe de votre service est posée automatiquement sur la zone de contenu :
          <code>var(--service)</code> et <code>var(--service-clair)</code> prennent alors votre couleur.</p>
        <pre><code>{{ code.couleurs }}</code></pre>
      </section>

      <!-- TYPOGRAPHIE -->
      <section class="carte">
        <h2>Typographie</h2>
        <p><b>Bricolage Grotesque</b> pour les titres, <b>Atkinson Hyperlegible</b> pour le texte (conçue pour la lisibilité).</p>
        <h1>Titre de page (h1)</h1>
        <h2>Titre de section (h2)</h2>
        <h3>Sous-titre (h3)</h3>
        <p>Texte courant. Les phrases restent courtes, à la voix active, avec des verbes simples.</p>
        <p class="muet">Texte secondaire (classe <code>muet</code>).</p>
      </section>

      <!-- BOUTONS -->
      <section class="carte">
        <h2>Boutons</h2>
        <div class="boutons-ligne">
          <button>Enregistrer</button>
          <button class="sec">Annuler</button>
          <button class="danger">Supprimer</button>
          <button class="danger plein">Confirmer la suppression</button>
          <button class="petit">Petit</button>
          <button class="sec petit"><app-icone nom="plus" [taille]="16" /> Avec icône</button>
          <button class="lien">Lien</button>
          <button disabled>Désactivé</button>
        </div>
        <pre><code>{{ code.boutons }}</code></pre>
      </section>

      <div class="deux">
        <!-- BADGES -->
        <section class="carte">
          <h2>Badges de statut</h2>
          <div class="boutons-ligne">
            <span class="badge vert">Confirmée</span>
            <span class="badge bleu">En ligne</span>
            <span class="badge orange">En attente</span>
            <span class="badge rouge">Annulée</span>
            <span class="badge violet">Propriétaire</span>
            <span class="badge gris">Archivé</span>
            <span class="ms2"><span class="badge service">Réservation</span></span>
          </div>
          <pre><code>{{ code.badges }}</code></pre>
        </section>

        <!-- AVATARS ET ICONES -->
        <section class="carte">
          <h2>Avatars et icônes</h2>
          <div class="boutons-ligne">
            <app-avatar id="roua.fatnassi" /> <app-avatar id="amine.benali" /> <app-avatar id="sarra.trabelsi" [taille]="40" />
          </div>
          <div class="boutons-ligne">
            @for (i of icones; track i) { <span class="icone-demo" [title]="i"><app-icone [nom]="i" /></span> }
          </div>
          <pre><code>{{ code.avatars }}</code></pre>
        </section>
      </div>

      <!-- FORMULAIRE -->
      <section class="carte">
        <h2>Formulaire</h2>
        <div class="deux">
          <label class="champ">Titre <input [(ngModel)]="exemple.titre" placeholder="ex. Révision Java"></label>
          <label class="champ">Mode
            <select [(ngModel)]="exemple.mode"><option>En ligne</option><option>Présentiel</option></select>
          </label>
        </div>
        <label class="champ">Description <textarea rows="2" placeholder="Facultatif"></textarea>
          <span class="aide">Texte d'aide sous un champ.</span></label>
        <label class="case"><input type="checkbox" checked> Afficher les éléments archivés</label>
        <pre><code>{{ code.formulaire }}</code></pre>
      </section>

      <!-- EN-TETE, CARTE, LISTE, JAUGE -->
      <section class="carte">
        <h2>En-tête de page, carte, liste et jauge</h2>
        <div class="demo ms5">
          <div class="entete">
            <div><h1>Groupes d'étude</h1><p>Trouvez un groupe pour réviser ensemble.</p></div>
            <button>Nouveau groupe</button>
          </div>
          <div class="carte service">
            <h3 style="margin-top:0">Carte aux couleurs du service</h3>
            <div class="membre"><app-avatar id="amine.benali" /><div class="membre-info"><b>Amine Benali</b><small class="muet">membre depuis le 10 déc.</small></div><span class="badge vert">Membre actif</span></div>
            <div class="membre"><app-avatar id="sarra.trabelsi" /><div class="membre-info"><b>Sarra Trabelsi</b><small class="muet">demande du 11 déc.</small></div><span class="badge orange">En attente</span></div>
            <div class="jauge-ligne"><div class="jauge"><span style="width: 60%"></span></div><small>6/10 membres</small></div>
          </div>
        </div>
        <pre><code>{{ code.carte }}</code></pre>
      </section>

      <!-- ONGLETS, SEGMENTS, TABLEAU -->
      <section class="carte">
        <h2>Onglets, filtres et tableau</h2>
        <div class="ms4">
          <div class="onglets">
            <button [class.on]="onglet() === 1" (click)="onglet.set(1)">Publications <span class="compteur">12</span></button>
            <button [class.on]="onglet() === 2" (click)="onglet.set(2)">Commentaires <span class="compteur">4</span></button>
          </div>
        </div>
        <div class="barre-filtres">
          <div class="segments">
            <button [class.on]="segment() === 1" (click)="segment.set(1)">Tous</button>
            <button [class.on]="segment() === 2" (click)="segment.set(2)">Les miens</button>
          </div>
          <input class="large" placeholder="Rechercher…">
        </div>
        <div class="carte sans-marge">
          <table>
            <thead><tr><th>Code</th><th>Nom</th><th>Statut</th><th></th></tr></thead>
            <tbody>
              <tr><td><b>JAVA</b></td><td>Programmation Java</td><td><span class="badge vert">Actif</span></td>
                <td class="actions-droite"><button class="sec petit">Modifier</button><button class="danger petit">Supprimer</button></td></tr>
              <tr><td><b>BDD</b></td><td>Bases de données</td><td><span class="badge gris">Archivé</span></td>
                <td class="actions-droite"><button class="sec petit">Modifier</button><button class="danger petit">Supprimer</button></td></tr>
            </tbody>
          </table>
        </div>
        <pre><code>{{ code.tableau }}</code></pre>
      </section>

      <!-- MODALE, CONFIRMATION, NOTIFICATION -->
      <section class="carte">
        <h2>Fenêtre, confirmation et notification</h2>
        <div class="boutons-ligne">
          <button class="sec" (click)="modal.set(true)">Ouvrir une fenêtre</button>
          <button class="sec" (click)="confirmer()">Demander une confirmation</button>
          <button class="sec" (click)="ui.toast('Matière JAVA enregistrée')">Notification de succès</button>
          <button class="sec" (click)="ui.toast('Ce code de matière est déjà utilisé.', 'ko')">Notification d'erreur</button>
        </div>
        <pre><code>{{ code.modal }}</code></pre>
      </section>

      <app-modal [ouvert]="modal()" titre="Nouvelle matière" (fermer)="modal.set(false)">
        <label class="champ">Code <input placeholder="ex. JAVA"></label>
        <div class="boutons"><button class="sec" (click)="modal.set(false)">Annuler</button><button (click)="modal.set(false)">Créer</button></div>
      </app-modal>
    </main>
  `,
  styles: [`
    :host { display: block; padding-bottom: 60px; }
    .kit-conteneur { max-width: 1040px; margin: 0 auto; padding: 0 28px; }
    .kit-tete { background: var(--surface); border-bottom: 1px solid var(--bord); margin-bottom: 32px; }
    .kit-tete-int { display: flex; justify-content: space-between; align-items: center; height: 64px; }
    .regles { margin: 0; padding-left: 20px; display: flex; flex-direction: column; gap: 6px; }
    .nuancier { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 12px; margin-bottom: 8px; }
    .nuance { display: flex; flex-direction: column; gap: 2px; font-size: 14px; }
    .nuance span { height: 44px; border-radius: var(--rayon-s); border: 1px solid var(--bord); margin-bottom: 6px; }
    .nuance code { font-size: 12px; align-self: flex-start; }
    .icone-demo { width: 40px; height: 40px; display: grid; place-items: center; border: 1px solid var(--bord); border-radius: var(--rayon-s); color: var(--encre); }
    .demo { background: var(--fond); border-radius: var(--rayon); padding: 20px; margin-bottom: 12px; }
    pre { margin-top: 14px; }
    pre code { background: none; padding: 0; }
  `]
})
export class KitUiPage {
  ui = inject(Ui);
  services = SERVICES;
  modal = signal(false);
  onglet = signal(1);
  segment = signal(1);
  exemple = { titre: '', mode: 'En ligne' };
  icones = ['livre', 'porte', 'loupe', 'megaphone', 'alerte', 'cloche', 'utilisateur', 'maison', 'calendrier', 'groupe', 'plus', 'sortie', 'menu'];

  couleurs = [
    { nom: 'Encre (marque)', var: '--encre' }, { nom: 'Signal', var: '--signal' },
    { nom: 'Fond', var: '--fond' }, { nom: 'Surface', var: '--surface' }, { nom: 'Bordure', var: '--bord' },
    { nom: 'Texte', var: '--texte' }, { nom: 'Texte muet', var: '--muet' },
    { nom: 'Succès', var: '--succes' }, { nom: 'Info', var: '--info' }, { nom: 'Alerte', var: '--alerte' }, { nom: 'Danger', var: '--danger' }
  ];

  async confirmer() {
    const ok = await this.ui.confirmer('Supprimer définitivement cette matière ?', 'Supprimer');
    this.ui.toast(ok ? 'Matière supprimée' : 'Suppression annulée');
  }

  code = {
    couleurs: `/* Dans votre SCSS : jamais de couleur en dur */
.ma-carte { border-left: 4px solid var(--service); background: var(--surface); }

/* Hors de l'application (ex. landing), choisir la couleur d'un service : */
<div class="ms3"> ... var(--service) = couleur Objets perdus ... </div>`,
    boutons: `<button>Enregistrer</button>                   <!-- action principale (une par écran) -->
<button class="sec">Annuler</button>
<button class="danger">Supprimer</button>
<button class="sec petit"><app-icone nom="plus" [taille]="16" /> Ajouter</button>
<a class="bouton" routerLink="/app">Lien en forme de bouton</a>`,
    badges: `<span class="badge vert">Confirmée</span>
<span class="badge orange">En attente</span>
<span class="badge rouge">Annulée</span>`,
    avatars: `<app-avatar [id]="etudiantId" [taille]="36" />
<app-icone nom="livre" [taille]="20" />`,
    formulaire: `<label class="champ">Titre <input name="titre" [(ngModel)]="form.titre" required></label>
<div class="deux"> <label class="champ">…</label> <label class="champ">…</label> </div>
<label class="case"><input type="checkbox"> Afficher les archivés</label>`,
    carte: `<div class="entete">
  <div><h1>Titre</h1><p>Une phrase qui explique la page.</p></div>
  <button>Action principale</button>
</div>
<div class="carte service">           <!-- carte avec liseré de la couleur du service -->
  <div class="membre"> <app-avatar … /> <div class="membre-info"><b>Nom</b><small>détail</small></div> </div>
  <div class="jauge-ligne"><div class="jauge"><span [style.width.%]="60"></span></div><small>6/10</small></div>
</div>`,
    tableau: `<div class="onglets"><button class="on">Onglet <span class="compteur">12</span></button></div>
<div class="barre-filtres"><div class="segments"><button class="on">Tous</button></div></div>
<div class="carte sans-marge"><table> … <td class="actions-droite">…</td> … </table></div>`,
    modal: `<app-modal [ouvert]="ouvert()" titre="Nouvelle matière" (fermer)="ouvert.set(false)"> … </app-modal>

ui = inject(Ui);
this.ui.toast('Matière enregistrée');                  // succès
this.ui.toast('Ce code existe déjà.', 'ko');           // erreur
if (await this.ui.confirmer('Supprimer ?', 'Supprimer')) { … }`
  };
}
