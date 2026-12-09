import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommunityApi, errorText, initials } from './core/community-api';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet, FormsModule],
  template: `
    <div class="app-shell">
      <aside class="sidebar">
        <a routerLink="/" class="brand" aria-label="CampusFind — accueil">
          <span class="brand-mark"><span>✦</span></span>
          <span class="brand-copy"><b>campus<span>find</span></b><small>LA VIE DE CAMPUS, ENSEMBLE</small></span>
        </a>

        <div class="sidebar-section-title">ESPACE ÉTUDIANT</div>
        <nav aria-label="Navigation principale">
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{exact:true}" class="nav-link">
            <span class="nav-icon">▦</span> Tableau de bord
          </a>
          <a routerLink="/groupes" routerLinkActive="active" class="nav-link">
            <span class="nav-icon">◉</span> Groupes d'étude
          </a>
          <a routerLink="/seances" routerLinkActive="active" class="nav-link">
            <span class="nav-icon">▤</span> Mes séances
          </a>
        </nav>

        <div class="sidebar-spacer"></div>
        <div class="focus-card">
          <span class="focus-illustration">✳</span>
          <b>Chaque progrès compte.</b>
          <p>Apprendre ensemble, c'est aller plus loin.</p>
          <a routerLink="/groupes" class="focus-link">Explorer les groupes <span>↗</span></a>
        </div>
        <div class="sidebar-foot"><span class="status-dot"></span> Study Community Service <span class="v-dot">v1.0</span></div>
      </aside>

      <div class="content-shell">
        <header class="topbar">
          <div class="topbar-path"><span>CampusFind</span> <span class="slash">/</span> Communauté étudiante</div>
          <div class="topbar-actions">
            <div class="demo-label"><span class="demo-indicator"></span> MODE DÉMONSTRATION</div>
            <button class="user-chip" type="button" (click)="showUser = !showUser" aria-label="Changer d'utilisateur de démonstration">
              <span class="avatar avatar-teal">{{ avatar(api.actor()) }}</span>
              <span class="user-chip-name">{{ api.actor() }}</span>
              <span class="chevron">⌄</span>
            </button>
          </div>
          @if (showUser) {
            <div class="user-popover">
              <b>Changer de profil de démo</b>
              <p>Essaie différents rôles et adhésions.</p>
              <label for="demo-user">Identifiant étudiant</label>
              <input id="demo-user" [(ngModel)]="draftUser" placeholder="ex. roua.fatnassi" (keydown.enter)="applyUser()">
              @if (userError) { <span class="form-error">{{userError}}</span> }
              <button class="btn btn-primary btn-full" type="button" (click)="applyUser()">Utiliser ce profil</button>
              <div class="quick-users">
                <button type="button" (click)="chooseUser('roua.fatnassi')">Roua</button>
                <button type="button" (click)="chooseUser('amine.benali')">Amine</button>
                <button type="button" (click)="chooseUser('sarra.trabelsi')">Sarra</button>
              </div>
              <small>Ce sélecteur sert uniquement à la démo locale. Authentification Keycloak à intégrer.</small>
            </div>
          }
        </header>

        <main class="page-container"><router-outlet /></main>
        <footer class="footer">© CampusFind · Study Community Service <span>Conçu pour étudier ensemble, simplement.</span></footer>
      </div>
    </div>
    <nav class="mobile-nav" aria-label="Navigation mobile">
      <a routerLink="/" routerLinkActive="mobile-active" [routerLinkActiveOptions]="{exact:true}"><span>▦</span>Accueil</a>
      <a routerLink="/groupes" routerLinkActive="mobile-active"><span>◉</span>Groupes</a>
      <a routerLink="/seances" routerLinkActive="mobile-active"><span>▤</span>Séances</a>
    </nav>
  `
})
export class AppComponent {
  readonly api = inject(CommunityApi);
  private router = inject(Router);
  showUser = false;
  draftUser = this.api.actor();
  userError = '';
  avatar = initials;

  chooseUser(value: string) { this.draftUser = value; this.applyUser(); }
  applyUser() {
    try {
      this.api.changeActor(this.draftUser);
      this.showUser = false; this.userError = '';
      this.router.navigateByUrl('/').then(() => window.location.reload());
    } catch (err) { this.userError = errorText(err); }
  }
}
