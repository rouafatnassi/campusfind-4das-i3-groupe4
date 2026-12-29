import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Modal } from '../../components/modal';
import { Session } from '../../core/session';
import { Ui } from '../../core/ui';
import { AdminApi, Compte, Statut } from './admin.api';

@Component({
  selector: 'app-utilisateurs',
  imports: [FormsModule, Modal],
  template: `
    <div class="entete"><div><h1>Gestion des utilisateurs</h1>
      <p>Les comptes et les rôles se créent dans Keycloak. Un compte apparaît ici après sa première connexion.</p></div></div>

    <div class="barre-filtres">
      <input class="large" type="search" placeholder="Nom, pseudo ou email" [ngModel]="recherche()" (ngModelChange)="recherche.set($event)">
      <select [ngModel]="filtre()" (ngModelChange)="filtre.set($event)">
        <option value="">Tous les statuts</option>
        @for (s of statuts; track s) { <option [value]="s">{{ s }}</option> }
      </select>
    </div>

    <div class="carte sans-marge" style="overflow-x: auto">
      <table>
        <thead><tr><th>Nom</th><th>Email</th><th>Rôle</th><th>Statut</th><th></th></tr></thead>
        <tbody>
          @for (c of visibles(); track c.id) {
            <tr>
              <td><b>{{ c.firstName }} {{ c.lastName }}</b><br><small class="muet">{{ c.pseudo }}</small></td>
              <td>{{ c.email }}</td>
              <td><span class="badge gris">{{ c.role }}</span></td>
              <td><span class="badge" [class.vert]="c.status === 'ACTIVE'" [class.orange]="c.status !== 'ACTIVE'">{{ c.status }}</span></td>
              <td><div class="actions-droite">
                <button class="sec petit" (click)="edition.set({ ...c })">Modifier</button>
                @if (String(c.id) !== session.id()) {
                  <button class="petit" [class.danger]="c.status === 'ACTIVE'" (click)="basculer(c)">
                    {{ c.status === 'ACTIVE' ? 'Désactiver' : 'Réactiver' }}</button>
                }
              </div></td>
            </tr>
          } @empty { <tr><td colspan="5" class="vide">Aucun utilisateur.</td></tr> }
        </tbody>
      </table>
    </div>

    <app-modal [ouvert]="!!edition()" titre="Modifier l'utilisateur" (fermer)="edition.set(null)">
      @if (edition(); as e) {
        <form (ngSubmit)="enregistrer(e)" #f="ngForm">
          <label class="champ">Prénom <input name="firstName" [(ngModel)]="e.firstName" required maxlength="80"></label>
          <label class="champ">Nom <input name="lastName" [(ngModel)]="e.lastName" required maxlength="80"></label>
          <label class="champ">Pseudo <input name="pseudo" [(ngModel)]="e.pseudo" required maxlength="40"></label>
          <label class="champ">Statut
            <select name="status" [(ngModel)]="e.status" [disabled]="String(e.id) === session.id()">
              @for (s of statuts; track s) { <option [value]="s">{{ s }}</option> }
            </select></label>
          <div class="boutons"><button type="submit" [disabled]="f.invalid">Enregistrer</button></div>
        </form>
      }
    </app-modal>
  `
})
export class UtilisateursPage {
  private api = inject(AdminApi);
  private ui = inject(Ui);
  session = inject(Session);
  String = String;
  statuts: Statut[] = ['ACTIVE', 'INACTIVE', 'SUSPENDED'];
  comptes = signal<Compte[]>([]);
  recherche = signal('');
  filtre = signal('');
  edition = signal<Compte | null>(null);
  visibles = computed(() => {
    const q = this.recherche().trim().toLowerCase();
    return this.comptes().filter(c => (!this.filtre() || c.status === this.filtre())
      && `${c.firstName} ${c.lastName} ${c.pseudo} ${c.email}`.toLowerCase().includes(q));
  });

  constructor() { this.charger(); }
  charger() { this.api.lister().subscribe(c => this.comptes.set(c)); }

  async basculer(c: Compte) {
    const actif = c.status === 'ACTIVE';
    if (actif && !await this.ui.confirmer(`Désactiver le compte de ${c.firstName} ${c.lastName} ?`, 'Désactiver')) return;
    this.enregistrer({ ...c, status: actif ? 'INACTIVE' : 'ACTIVE' });
  }

  enregistrer(c: Compte) {
    this.api.modifier(c).subscribe(() => {
      this.edition.set(null);
      this.ui.toast('Compte mis à jour');
      this.charger();
    });
  }
}
