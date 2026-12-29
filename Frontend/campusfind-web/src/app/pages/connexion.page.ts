import { Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Session } from '../core/session';
import { keycloak, seConnecter, seDeconnecter } from '../core/auth';

@Component({
  selector: 'app-connexion',
  imports: [RouterLink],
  template: `
    <main class="boite carte">
      <a routerLink="/" class="logo"><span class="logo-icone"></span> CampusFind</a>
      <h1>Connexion</h1>
      @if (session.erreur()) {
        <p class="alerte" role="alert">{{ session.erreur() }}</p>
        <button (click)="deconnecter()">Se déconnecter</button>
      } @else {
        <p class="muet">Vous serez redirigé vers la page sécurisée de l'authentification.</p>
        <button (click)="connecter()">Se connecter</button>
        <p>Pas encore de compte ? <a routerLink="/inscription">S'inscrire</a></p>
      }
    </main>
  `,
  styles: [`.boite { max-width: 420px; margin: 12vh auto; display: flex; flex-direction: column; gap: 14px; text-align: center; }`]
})
export class ConnexionPage implements OnInit {
  session = inject(Session);
  private router = inject(Router);

  ngOnInit() {
    if (this.session.id()) this.router.navigate([this.session.estAdmin() ? '/admin' : '/app'], { replaceUrl: true });
  }
  connecter() { seConnecter(); }
  deconnecter() { if (keycloak.authenticated) seDeconnecter(); }
}
