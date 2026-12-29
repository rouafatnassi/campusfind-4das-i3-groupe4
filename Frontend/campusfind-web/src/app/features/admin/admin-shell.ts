import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Session } from '../../core/session';
import { seDeconnecter } from '../../core/auth';

@Component({
  selector: 'app-admin-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="app ms1">
      <aside class="barre">
        <a routerLink="/admin" class="logo"><span class="logo-icone"></span> CampusFind Admin</a>
        <a class="nav-lien" routerLink="/admin" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">Accueil</a>
        <a class="nav-lien" routerLink="/admin/utilisateurs" routerLinkActive="on">Utilisateurs</a>
        <a class="nav-lien" routerLink="/admin/salles" routerLinkActive="on">Salles</a>
        <a class="nav-lien" routerLink="/admin/expression" routerLinkActive="on">Modération Expression</a>
        <span class="muet">{{ session.nom() }}</span>
        <button class="sec petit" (click)="deconnecter()">Se déconnecter</button>
      </aside>
      <main class="contenu"><router-outlet /></main>
    </div>
  `,
  styles: [`
    .barre { display: flex; flex-direction: column; gap: 8px; padding: 22px 14px; background: var(--surface); border-right: 1px solid var(--bord); }
    .barre .logo { margin-bottom: 14px; }
  `]
})
export class AdminShell {
  session = inject(Session);
  deconnecter() { seDeconnecter(); }
}
