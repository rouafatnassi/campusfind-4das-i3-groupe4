import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { Api } from './core/api';
import { Journal } from './core/journal';
import { Ui } from './core/ui';
import { Avatar } from './components/avatar';
import { nomAffiche } from './core/labels';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, FormsModule, Avatar],
  template: `
    <div class="app">
      <aside class="sidebar">
        <a routerLink="/" class="logo"><span class="logo-icone">CF</span> CampusFind</a>
        <span class="sous-logo">Study Community</span>

        <nav>
          <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">Tableau de bord</a>
          <a routerLink="/groupes" routerLinkActive="on">Groupes d'étude</a>
          <a routerLink="/seances" routerLinkActive="on">Mes séances</a>
          <a routerLink="/matieres" routerLinkActive="on">Matières</a>
        </nav>

        <div class="profil">
          <app-avatar [id]="api.etudiant()" [taille]="36" />
          <div>
            <small class="muet">Connecté en tant que</small>
            <select [ngModel]="api.etudiant()" (ngModelChange)="api.changerEtudiant($event)" aria-label="Changer d'étudiant">
              @for (e of etudiants; track e) { <option [value]="e">{{ nom(e) }}</option> }
            </select>
          </div>
        </div>
      </aside>

      <main class="contenu"><router-outlet /></main>
    </div>

    <!-- Notifications -->
    <div class="toasts">
      @for (t of ui.toasts(); track t.id) { <div class="toast" [class.ko]="t.type === 'ko'">{{ t.texte }}</div> }
    </div>

    <!-- Boite de confirmation -->
    @if (ui.confirmation(); as c) {
      <div class="overlay" (click)="ui.repondre(false)">
        <div class="modal petit" (click)="$event.stopPropagation()">
          <div class="modal-corps">
            <p>{{ c.message }}</p>
            <div class="boutons">
              <button class="sec" (click)="ui.repondre(false)">Annuler</button>
              <button class="danger plein" (click)="ui.repondre(true)">{{ c.bouton }}</button>
            </div>
          </div>
        </div>
      </div>
    }

    <!-- Console API : codes HTTP de chaque requete (pour les tests du CRUD) -->
    <button class="console-bouton" (click)="console.set(!console())">
      Console API @if (erreurs() > 0) { <span class="pastille">{{ erreurs() }}</span> }
    </button>
    @if (console()) {
      <section class="console">
        <header><b>Console API</b> <small class="muet">toutes les requêtes passent par la Gateway :8090</small>
          <span class="espace"></span>
          <button class="lien" (click)="journal.vider()">vider</button>
          <button class="icone" (click)="console.set(false)">✕</button>
        </header>
        <div class="console-lignes">
          @for (l of journal.lignes(); track $index) {
            <div class="req" [class.ko]="!l.ok">
              <span>{{ l.heure }}</span><span class="code">{{ l.status }}</span>
              <span>{{ l.methode }}</span><span class="u">{{ l.url }}</span>
              @if (!l.ok) { <span class="err">{{ l.message }}</span> }
            </div>
          } @empty { <p class="muet">Aucune requête.</p> }
        </div>
      </section>
    }
  `
})
export class AppComponent {
  api = inject(Api);
  ui = inject(Ui);
  journal = inject(Journal);
  console = signal(false);
  etudiants = ['roua.fatnassi', 'amine.benali', 'sarra.trabelsi'];
  nom = nomAffiche;
  erreurs = () => this.journal.lignes().filter(l => !l.ok).length;
}
