import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Session, Utilisateur } from '../core/session';
import { Annuaire } from '../core/annuaire';
import { SERVICES } from '../core/services';
import { Avatar } from '../components/avatar';

/**
 * Connexion. En attendant Keycloak (S8), l'etudiant saisit son identifiant numerique User Management (MS1).
 * L'identifiant est VERIFIE chez MS1 (via Study Community et OpenFeign) : un id inconnu est refuse,
 * et le nom affiche est celui enregistre dans User Management.
 */
@Component({
  selector: 'app-connexion',
  imports: [FormsModule, RouterLink, Avatar],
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

          @if (session.recents().length) {
            <span class="etiquette-champ">Comptes récents</span>
            <div class="comptes">
              @for (c of session.recents(); track c.id) {
                <button type="button" class="compte" [class.choisi]="identifiant === c.id" (click)="choisir(c)">
                  <app-avatar [id]="c.id" [nomComplet]="c.nom" [taille]="34" />
                  <span><b>{{ c.nom }}</b><small class="muet">n°{{ c.id }}</small></span>
                </button>
              }
            </div>
          }

          <label class="champ">Identifiant étudiant (User Management)
            <input name="identifiant" [(ngModel)]="identifiant" required pattern="[0-9]{1,18}" inputmode="numeric"
                   placeholder="ex. 1" autocomplete="username" (ngModelChange)="erreur.set('')">
            <span class="aide">L'identifiant de votre compte dans User Management. Le même pour tous les services.</span>
          </label>

          @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }

          <button type="submit" class="plein" [disabled]="f.invalid || verification()">
            {{ verification() ? 'Vérification auprès de User Management…' : 'Se connecter' }}
          </button>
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
    .etiquette-champ { display: block; font-weight: 700; font-size: 14px; margin-bottom: 8px; color: var(--encre); }
    .comptes { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin-bottom: 20px; }
    .compte { display: flex; align-items: center; gap: 10px; text-align: left; background: var(--surface); color: var(--texte);
              border: 1px solid var(--bord); padding: 8px 10px; font-weight: 400; }
    .compte:hover { border-color: var(--bord-fort); filter: none; }
    .compte.choisi { border-color: var(--encre); box-shadow: inset 0 0 0 1px var(--encre); }
    .compte span { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
    .compte b { color: var(--encre); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .alerte { margin: 0 0 14px; }
    .retour-accueil { display: block; text-align: center; margin-top: 18px; color: var(--muet); font-size: 14px; }
    @media (max-width: 860px) {
      .page { grid-template-columns: 1fr; }
      .cote { padding: 24px; }
      .cote h2, .lignes { display: none; }
    }
  `]
})
export class ConnexionPage {
  session = inject(Session);
  private annuaire = inject(Annuaire);
  private router = inject(Router);
  services = SERVICES;
  identifiant = '';
  verification = signal(false);
  erreur = signal('');

  choisir(c: Utilisateur) { this.identifiant = c.id; this.erreur.set(''); }

  connecter() {
    const id = this.identifiant.trim();
    if (!/^\d{1,18}$/.test(id)) { this.erreur.set('Identifiant invalide : saisissez un nombre (ex. 1).'); return; }
    this.verification.set(true);
    this.erreur.set('');
    this.annuaire.verifier(id).subscribe({
      next: etudiant => {
        this.verification.set(false);
        this.session.connecter({ id: etudiant.id, nom: etudiant.nom });
        this.router.navigate(['/app']);
      },
      error: (e: HttpErrorResponse) => {
        this.verification.set(false);
        this.erreur.set(messageConnexion(e, id));
      }
    });
  }
}

function messageConnexion(e: HttpErrorResponse, id: string): string {
  switch (e.status) {
    case 0: return 'Le serveur ne répond pas. Vérifiez que la Gateway (port 8090) est démarrée.';
    case 404: return `Aucun étudiant n°${id} dans User Management. Vérifiez l'identifiant.`;
    case 400: return 'Identifiant invalide : saisissez un nombre (ex. 1).';
    case 502: return 'User Management refuse l\'accès à Study Community : vérifiez le client Keycloak study-community-client (rôle ADMIN).';
    case 503: return 'User Management ou Keycloak est indisponible. Démarrez-les puis réessayez.';
    default: return (typeof e.error === 'object' && (e.error?.message || e.error?.detail))
      || 'Connexion impossible pour le moment. Réessayez dans quelques instants.';
  }
}
