import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { StudyCommunityApi } from '../study-community.api';
import { Matiere } from '../study-community.models';
import { Ui } from '../../../core/ui';
import { Modal } from '../../../components/modal';
import { Badge } from '../components/badge';

/** CRUD complet de l'entite Matiere (+ desactiver() du diagramme). */
@Component({
  selector: 'app-matieres',
  imports: [FormsModule, Modal, Badge],
  styleUrl: '../study-community.scss',
  template: `
    <div class="entete">
      <div>
        <h1>Matières</h1>
        <p class="muet">Les matières servent à classer les groupes d'étude.</p>
      </div>
      <button (click)="nouvelle()">+ Nouvelle matière</button>
    </div>

    <div class="barre-filtres">
      <input [(ngModel)]="filtre" placeholder="Rechercher par code ou nom…" class="large">
    </div>

    <div class="carte sans-marge">
      <table>
        <thead><tr><th>Code</th><th>Nom</th><th>Niveau</th><th>Statut</th><th>Créée le</th><th></th></tr></thead>
        <tbody>
          @for (m of filtrees(); track m.id) {
            <tr [class.attenue]="!m.active">
              <td><b>{{ m.code }}</b></td>
              <td>{{ m.nom }}</td>
              <td>{{ m.niveau }}</td>
              <td><app-badge [valeur]="m.active ? 'ACTIF' : 'ARCHIVE'" /></td>
              <td class="muet">{{ m.creeLe.slice(0, 10) }}</td>
              <td class="actions-droite">
                <button class="sec petit" (click)="editer(m)">Modifier</button>
                @if (m.active) {
                  <button class="sec petit" (click)="desactiver(m)">Désactiver</button>
                } @else {
                  <button class="sec petit" (click)="activer(m)">Réactiver</button>
                }
                <button class="danger petit" (click)="supprimer(m)">Supprimer</button>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="vide">Aucune matière. Créez la première avec « Nouvelle matière ».</td></tr>
          }
        </tbody>
      </table>
    </div>

    <app-modal [ouvert]="modal()" [titre]="edition() ? 'Modifier la matière' : 'Nouvelle matière'" (fermer)="modal.set(false)">
      <form (ngSubmit)="enregistrer()" #f="ngForm">
        <label class="champ">Code <input name="code" [(ngModel)]="form.code" required maxlength="25" placeholder="ex. JAVA"></label>
        <label class="champ">Nom <input name="nom" [(ngModel)]="form.nom" required maxlength="120" placeholder="ex. Programmation Java"></label>
        <label class="champ">Niveau <input name="niveau" [(ngModel)]="form.niveau" required maxlength="50" placeholder="ex. 4DAS"></label>
        <div class="boutons">
          <button type="button" class="sec" (click)="modal.set(false)">Annuler</button>
          <button type="submit" [disabled]="f.invalid">{{ edition() ? 'Enregistrer' : 'Créer' }}</button>
        </div>
      </form>
    </app-modal>
  `
})
export class MatieresPage implements OnInit {
  private api = inject(StudyCommunityApi);
  private ui = inject(Ui);

  matieres = signal<Matiere[]>([]);
  modal = signal(false);
  edition = signal<Matiere | null>(null);
  filtre = '';
  form = { code: '', nom: '', niveau: '' };


  ngOnInit() { this.charger(); }

  charger() {
    this.api.matieres().subscribe({ next: l => this.matieres.set(l), error: () => {} });
  }

  /** Filtrage local (recalcule a chaque detection de changement). */
  filtrees(): Matiere[] {
    const t = this.filtre.toLowerCase().trim();
    return t ? this.matieres().filter(m => (m.code + ' ' + m.nom).toLowerCase().includes(t)) : this.matieres();
  }

  nouvelle() {
    this.edition.set(null);
    this.form = { code: '', nom: '', niveau: '' };
    this.modal.set(true);
  }

  editer(m: Matiere) {
    this.edition.set(m);
    this.form = { code: m.code, nom: m.nom, niveau: m.niveau };
    this.modal.set(true);
  }

  enregistrer() {
    const m = this.edition();
    const req = m ? this.api.modifierMatiere(m.id, this.form) : this.api.creerMatiere(this.form);
    req.subscribe({
      next: r => {
        this.ui.toast(m ? `Matière ${r.code} modifiée` : `Matière ${r.code} créée`);
        this.modal.set(false);
        this.charger();
      },
      error: () => {}
    });
  }

  desactiver(m: Matiere) {
    this.api.desactiverMatiere(m.id).subscribe({
      next: () => { this.ui.toast(`Matière ${m.code} désactivée`); this.charger(); }, error: () => {}
    });
  }

  activer(m: Matiere) {
    this.api.activerMatiere(m.id).subscribe({
      next: () => { this.ui.toast(`Matière ${m.code} réactivée`); this.charger(); }, error: () => {}
    });
  }

  async supprimer(m: Matiere) {
    if (!(await this.ui.confirmer(`Supprimer définitivement la matière ${m.code} ?`, 'Supprimer'))) return;
    this.api.supprimerMatiere(m.id).subscribe({
      next: () => { this.ui.toast(`Matière ${m.code} supprimée`); this.charger(); }, error: () => {}
    });
  }
}
