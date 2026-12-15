import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Api } from '../core/api';
import { SERVICES } from '../core/services';

/**
 * Connexion. En attendant Keycloak (S8), l'etudiant s'identifie avec son identifiant
 * universitaire (prenom.nom), envoye ensuite dans l'entete X-Student-Id.
 */
@Component({
  selector: 'app-connexion',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page">
      <aside class="cote">
        <a routerLink="/" class="logo clair"><span class="logo-icone"></span> CampusFind</a>
        <div>
          <h2>Un seul compte pour tout le campus.</h2>
          <ul class="lignes">
            @for (s of services; track s.code) {
              <li [class]="s.code"><span class="trait"></span>{{ s.nom }}</li>
            }
          </ul>
        </div>
        <small>Projet Architecture Web Distribuée 2026-2027</small>
      </aside>

      <main class="formulaire">
        <form (ngSubmit)="connecter()" #f="ngForm">
          <h1>Connexion</h1>
          <p class="muet">Accédez à votre espace étudiant.</p>

          <label class="champ">Identifiant universitaire
            <input name="identifiant" [(ngModel)]="identifiant" required pattern="[A-Za-z0-9._-]{3,60}"
                   placeholder="prenom.nom" autocomplete="username" autofocus>
            <span class="aide">Le même identifiant que pour les autres services de l'université.</span>
          </label>

          <button type="submit" class="plein" [disabled]="f.invalid">Se connecter</button>
          <a routerLink="/" class="retour-accueil">Retour à l'accueil</a>
        </form>
      </main>
    </div>
  `,
  styles: [`
    .page { display: grid; grid-template-columns: 1fr 1.1fr; min-height: 100vh; background: var(--surface); }
    .cote { background: var(--encre); color: #C9D3E6; padding: 36px 48px; display: flex; flex-direction: column; justify-content: space-between; gap: 40px; }
    .logo.clair { color: #fff; }
    .logo.clair .logo-icone { background: #fff; }
    .logo.clair .logo-icone::before, .logo.clair .logo-icone::after { background: var(--encre); }
    .cote h2 { color: #fff; font-size: 34px; font-weight: 800; letter-spacing: -0.03em; max-width: 14ch; margin-bottom: 28px; }
    .lignes { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 12px; }
    .lignes li { display: flex; align-items: center; gap: 14px; font-weight: 700; color: #E6ECF6; }
    .trait { width: 28px; height: 5px; border-radius: 3px; background: var(--service); }
    .formulaire { display: grid; place-items: center; padding: 40px 24px; }
    form { width: 100%; max-width: 380px; }
    form h1 { font-size: 32px; font-weight: 800; letter-spacing: -0.03em; }
    form > p { margin-bottom: 28px; }
    button.plein { width: 100%; padding: 13px; font-size: 16px; margin-top: 6px; }
    .retour-accueil { display: block; text-align: center; margin-top: 18px; color: var(--muet); font-size: 14px; }
    @media (max-width: 860px) {
      .page { grid-template-columns: 1fr; }
      .cote { padding: 24px; }
      .cote h2, .lignes { display: none; }
    }
  `]
})
export class ConnexionPage {
  private api = inject(Api);
  private router = inject(Router);
  services = SERVICES;
  identifiant = '';

  connecter() {
    this.api.connecter(this.identifiant);
    this.router.navigate(['/app']);
  }
}
