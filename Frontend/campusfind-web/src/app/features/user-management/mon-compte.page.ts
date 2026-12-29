import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Profil, Session } from '../../core/session';
import { Ui } from '../../core/ui';

@Component({
  selector: 'app-mon-compte',
  imports: [FormsModule],
  template: `
    <div class="entete"><div><h1>Mon compte</h1><p>Modifiez vos informations personnelles.</p></div></div>
    <form class="carte" (ngSubmit)="enregistrer()" #f="ngForm">
      <div class="deux">
        <label class="champ">Prénom <input name="firstName" [(ngModel)]="d.firstName" required maxlength="80"></label>
        <label class="champ">Nom <input name="lastName" [(ngModel)]="d.lastName" required maxlength="80"></label>
      </div>
      <label class="champ">Pseudo <input name="pseudo" [(ngModel)]="d.pseudo" required maxlength="40"></label>
      <label class="champ">Email <input name="email" [value]="d.email" disabled>
        <span class="aide">L'email est géré par Keycloak.</span></label>
      <label class="champ">Photo (URL) <input name="profilePicture" [(ngModel)]="d.profilePicture" maxlength="500"></label>
      <label class="champ">Bio <textarea name="bio" rows="4" [(ngModel)]="d.bio" maxlength="1000"></textarea></label>
      <div class="boutons"><button type="submit" [disabled]="f.invalid || envoi()">Enregistrer</button></div>
    </form>
  `
})
export class MonComptePage {
  private http = inject(HttpClient);
  private session = inject(Session);
  private ui = inject(Ui);
  d: Profil = { ...this.session.profil()! };
  envoi = signal(false);

  enregistrer() {
    this.envoi.set(true);
    const { firstName, lastName, pseudo, profilePicture, bio } = this.d;
    this.http.put<Profil>('/api/users/me', { firstName, lastName, pseudo, profilePicture, bio }).subscribe({
      next: p => { this.session.definir(p); this.envoi.set(false); this.ui.toast('Profil mis à jour'); },
      error: () => this.envoi.set(false)
    });
  }
}
