import { Component, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { StudyCommunityApi } from '../study-community.api';
import { GroupeVue, Matiere, Visibilite } from '../study-community.models';
import { Ui } from '../../../core/ui';
import { Modal } from '../../../components/modal';
import { Badge } from '../components/badge';
import { nomAffiche } from '../../../core/format';

/** Liste des GroupeEtude : recherche, filtres, creation, adhesion. */
@Component({
  selector: 'app-groupes',
  imports: [FormsModule, RouterLink, Modal, Badge],
  styleUrl: '../study-community.scss',
  template: `
    <div class="entete">
      <div>
        <h1>Groupes d'étude</h1>
        <p class="muet">Trouvez un groupe pour réviser ensemble, ou créez le vôtre.</p>
      </div>
      <button (click)="ouvrirCreation()">+ Nouveau groupe</button>
    </div>

    <div class="barre-filtres">
      <div class="segments">
        <button [class.on]="vue() === 'tous'" (click)="vue.set('tous')">Tous</button>
        <button [class.on]="vue() === 'miens'" (click)="vue.set('miens')">Mes groupes</button>
      </div>
      <input [(ngModel)]="recherche" (keyup.enter)="charger()" placeholder="Rechercher un groupe…" class="large">
      <select [(ngModel)]="matiereFiltre">
        <option [ngValue]="null">Toutes les matières</option>
        @for (m of matieres(); track m.id) { <option [ngValue]="m.id">{{ m.code }} — {{ m.nom }}</option> }
      </select>
      <label class="case"><input type="checkbox" [(ngModel)]="archives" (ngModelChange)="charger()"> Archivés</label>
      <button class="sec" (click)="charger()">Rechercher</button>
    </div>

    <div class="grille">
      @for (v of filtres(); track v.groupe.id) {
        <article class="carte groupe" [class.attenue]="v.groupe.statut === 'ARCHIVE'">
          <div class="groupe-haut">
            <span class="etiquette">{{ codeMatiere(v.groupe.matiereId) }}</span>
            <app-badge [valeur]="v.groupe.visibilite" />
            @if (v.groupe.statut === 'ARCHIVE') { <app-badge valeur="ARCHIVE" /> }
            @if (v.membresActifs >= v.groupe.capaciteMax) { <span class="badge rouge">Complet</span> }
          </div>
          <h3><a [routerLink]="['/app/communaute/groupes', v.groupe.id]">{{ v.groupe.nom }}</a></h3>
          <p class="muet description">{{ v.groupe.description || 'Pas de description.' }}</p>
          <div class="jauge-ligne">
            <div class="jauge"><span [style.width.%]="100 * v.membresActifs / v.groupe.capaciteMax"></span></div>
            <small>{{ v.membresActifs }}/{{ v.groupe.capaciteMax }} membres</small>
          </div>
          <div class="groupe-bas">
            <small class="muet">par {{ nom(v.groupe.createurId) }}</small>
            @if (v.monStatut === 'ACTIVE') {
              <app-badge [valeur]="v.monRole" />
            } @else if (v.monStatut === 'EN_ATTENTE') {
              <app-badge valeur="EN_ATTENTE" />
            } @else if (v.groupe.statut === 'ACTIF' && v.monStatut !== 'EXCLUE' && v.membresActifs < v.groupe.capaciteMax) {
              <button class="petit" (click)="rejoindre(v)">{{ v.groupe.visibilite === 'PRIVE' ? 'Demander' : 'Rejoindre' }}</button>
            }
            <a class="bouton sec petit" [routerLink]="['/app/communaute/groupes', v.groupe.id]">Ouvrir</a>
          </div>
        </article>
      } @empty {
        <div class="vide carte">Aucun groupe ne correspond. Créez-en un avec « Nouveau groupe ».</div>
      }
    </div>

    <app-modal [ouvert]="creation()" titre="Nouveau groupe d'étude" (fermer)="creation.set(false)">
      <form (ngSubmit)="creer()" #f="ngForm">
        @if (!matieresActives().length) { <p class="alerte">Créez d'abord une matière active (menu Matières).</p> }
        <label class="champ">Matière
          <select name="matiereId" [(ngModel)]="form.matiereId" required>
            <option [ngValue]="null" disabled>Choisir…</option>
            @for (m of matieresActives(); track m.id) { <option [ngValue]="m.id">{{ m.code }} — {{ m.nom }}</option> }
          </select>
        </label>
        <label class="champ">Nom <input name="nom" [(ngModel)]="form.nom" required maxlength="140"></label>
        <label class="champ">Description <textarea name="description" [(ngModel)]="form.description" rows="3" maxlength="3000"></textarea></label>
        <div class="deux">
          <label class="champ">Capacité maximale <input name="cap" type="number" [(ngModel)]="form.capaciteMax" min="2" max="200" required></label>
          <label class="champ">Visibilité
            <select name="vis" [(ngModel)]="form.visibilite">
              <option value="PUBLIC">Public : adhésion immédiate</option>
              <option value="PRIVE">Privé : sur validation</option>
            </select>
          </label>
        </div>
        <div class="boutons">
          <button type="button" class="sec" (click)="creation.set(false)">Annuler</button>
          <button type="submit" [disabled]="f.invalid">Créer le groupe</button>
        </div>
      </form>
    </app-modal>
  `
})
export class GroupesPage {
  private api = inject(StudyCommunityApi);
  private ui = inject(Ui);
  private router = inject(Router);
  nom = nomAffiche;

  groupes = signal<GroupeVue[]>([]);
  matieres = signal<Matiere[]>([]);
  vue = signal<'tous' | 'miens'>('tous');
  creation = signal(false);
  recherche = '';
  archives = false;
  matiereFiltre: number | null = null;
  form: { matiereId: number | null; nom: string; description: string; capaciteMax: number; visibilite: Visibilite } =
      { matiereId: null, nom: '', description: '', capaciteMax: 10, visibilite: 'PUBLIC' };

  constructor() {
    this.api.matieres().subscribe({ next: l => this.matieres.set(l), error: () => {} });
    effect(() => { this.api.etudiant(); this.charger(); });
  }

  charger() {
    this.api.groupes(this.recherche, this.archives).subscribe({ next: l => this.groupes.set(l), error: () => {} });
  }

  filtres(): GroupeVue[] {
    return this.groupes()
        .filter(v => this.matiereFiltre === null || v.groupe.matiereId === this.matiereFiltre)
        .filter(v => this.vue() === 'tous' || v.monStatut === 'ACTIVE' || v.monStatut === 'EN_ATTENTE');
  }

  matieresActives() { return this.matieres().filter(m => m.active); }
  codeMatiere(id: number) { return this.matieres().find(m => m.id === id)?.code ?? 'Matière #' + id; }

  ouvrirCreation() {
    this.form = { matiereId: this.matieresActives()[0]?.id ?? null, nom: '', description: '', capaciteMax: 10, visibilite: 'PUBLIC' };
    this.creation.set(true);
  }

  creer() {
    this.api.creerGroupe(this.form).subscribe({
      next: v => {
        this.ui.toast(`Groupe « ${v.groupe.nom} » créé, vous en êtes propriétaire`);
        this.creation.set(false);
        this.router.navigate(['/app/communaute/groupes', v.groupe.id]);
      },
      error: () => {}
    });
  }

  rejoindre(v: GroupeVue) {
    this.api.rejoindre(v.groupe.id).subscribe({
      next: a => {
        this.ui.toast(a.statut === 'ACTIVE' ? `Vous avez rejoint « ${v.groupe.nom} »` : 'Demande envoyée au propriétaire');
        this.charger();
      },
      error: () => {}
    });
  }
}