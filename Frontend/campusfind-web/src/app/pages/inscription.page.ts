import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { sInscrire } from '../core/auth';

/** Le formulaire (avec le mot de passe) est celui de Keycloak : l'application ne le voit jamais. */
@Component({
  selector: 'app-inscription',
  imports: [RouterLink],
  template: `
    <main class="boite carte">
      <a routerLink="/" class="logo"><span class="logo-icone"></span> CampusFind</a>
      <h1>Créer un compte étudiant</h1>
      <p class="muet">Un seul compte pour tous les services du campus. Préparez votre nom, votre prénom et votre email.</p>
      <button (click)="inscrire()">Continuer vers l'inscription</button>
      <p>Déjà inscrit ? <a routerLink="/connexion">Se connecter</a></p>
    </main>
  `,
  styles: [`.boite { max-width: 440px; margin: 12vh auto; display: flex; flex-direction: column; gap: 14px; text-align: center; }`]
})
export class InscriptionPage {
  inscrire() { sInscrire(); }
}
