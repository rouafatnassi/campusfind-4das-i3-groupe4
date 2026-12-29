import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map } from 'rxjs';
import { Session } from '../core/session';
import { seDeconnecter } from '../core/auth';
import { SERVICES, serviceDeRoute } from '../core/services';
import { Avatar } from '../components/avatar';
import { Icone } from '../components/icone';
import { ClocheNotifications } from '../features/notifications/cloche-notifications';

/**
 * Shell commun de l'application (tous les microservices) :
 * barre laterale avec un lien par service + barre du haut.
 * La classe .msX du service courant est posee sur la zone de contenu :
 * vos pages prennent automatiquement la couleur de votre service.
 */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Avatar, Icone, ClocheNotifications],
  template: `
    <div class="app">
      <aside class="sidebar" [class.ouverte]="menuOuvert()" (click)="fermerSurMobile($event)">
        <a routerLink="/app" class="logo"><span class="logo-icone"></span> CampusFind</a>

        <nav aria-label="Navigation principale">
          <a class="nav-lien" routerLink="/app" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">
            <app-icone nom="maison" /> Accueil
          </a>

          <span class="nav-titre">Services</span>
          @for (s of services; track s.code) {
            <a class="nav-lien" [class]="'nav-lien ' + s.code" [routerLink]="s.route" routerLinkActive="on">
              <span class="trait"></span> {{ s.nom }}
              @if (!s.disponible) { <span class="tag">bientôt</span> }
            </a>
            @if (s.sousMenu && courant()?.code === s.code) {
              <div class="nav-sous" [class]="'nav-sous ' + s.code">
                @for (l of s.sousMenu; track l.route) { <a [routerLink]="l.route" routerLinkActive="on">{{ l.libelle }}</a> }
              </div>
            }
          }
        </nav>

        <div class="sidebar-pied">
          <app-avatar [id]="session.id()" [nomComplet]="session.nom()" [taille]="36" />
          <div class="qui"><b>{{ session.nom() }}</b><small class="muet">Étudiant n°{{ session.id() }}</small></div>
          <button class="icone" (click)="deconnecter()" title="Se déconnecter" aria-label="Se déconnecter"><app-icone nom="sortie" /></button>
        </div>
      </aside>

      <div class="zone" [class]="'zone ' + (courant()?.code ?? '')">
        <header class="topbar">
          <button class="icone burger" (click)="menuOuvert.set(true); $event.stopPropagation()" aria-label="Ouvrir le menu"><app-icone nom="menu" /></button>
          <span class="topbar-titre">
            @if (courant(); as s) { <span class="point-service"></span> {{ s.nom }} } @else { Accueil }
          </span>
          <span class="espace"></span>
          <span class="muet date-jour">{{ aujourdhui }}</span>
          <app-cloche-notifications />
        </header>
        <main class="contenu"><router-outlet /></main>
      </div>
    </div>
  `
})
export class AppShell {
  session = inject(Session);
  private router = inject(Router);
  services = SERVICES;
  menuOuvert = signal(false);
  aujourdhui = new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });

  private url = toSignal(this.router.events.pipe(
    filter(e => e instanceof NavigationEnd), map(e => (e as NavigationEnd).urlAfterRedirects)), { initialValue: this.router.url });
  courant = computed(() => serviceDeRoute(this.url()));

  fermerSurMobile(e: Event) {
    if ((e.target as HTMLElement).closest('a')) this.menuOuvert.set(false);
  }

  deconnecter() {
    seDeconnecter();
  }
}
