import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Modal } from '../../components/modal';
import { Ui } from '../../core/ui';
import { RoomReservationApi } from './room-reservation.api';
import {
  Equipment, LIBELLES_BRUIT, LIBELLES_STATUT_SALLE, LIBELLES_TYPE, StudySpace, StudySpaceRequest
} from './room-reservation.models';

/** Salle en cours de saisie : id = null pour une creation. */
interface Edition { id: number | null; salle: StudySpaceRequest; }

/** Espace admin : gestion des salles (MS2). Route protegee par adminGuard (/admin/salles). */
@Component({
  selector: 'app-admin-salles',
  imports: [FormsModule, Modal],
  template: `
    <div class="entete"><div><h1>Gestion des salles</h1>
      <p>Les salles disponibles peuvent être réservées par les étudiants.</p></div>
      <button (click)="nouvelle()">Ajouter une salle</button></div>

    <div class="barre-filtres">
      <input class="large" type="search" placeholder="Nom, bloc ou numéro" aria-label="Rechercher une salle"
        [ngModel]="recherche()" (ngModelChange)="recherche.set($event)">
    </div>

    <div class="carte sans-marge" style="overflow-x: auto">
      <table>
        <thead><tr><th>Salle</th><th>Type</th><th>Places</th><th>Horaires</th><th>Statut</th><th></th></tr></thead>
        <tbody>
          @for (s of visibles(); track s.id) {
            <tr>
              <td><b>{{ s.name }}</b><br><small class="muet">Bloc {{ s.location.block }} · Étage {{ s.location.floor }} · {{ s.location.roomName }}</small></td>
              <td>{{ types[s.spaceType] }}</td>
              <td>{{ s.capacity }}</td>
              <td>{{ s.openingTime.slice(0, 5) }} – {{ s.closingTime.slice(0, 5) }}</td>
              <td><span class="badge" [class.vert]="s.status === 'ACTIVE'" [class.orange]="s.status !== 'ACTIVE'">{{ statuts[s.status] }}</span></td>
              <td><div class="actions-droite">
                <button class="sec petit" (click)="modifier(s)">Modifier</button>
                <button class="petit danger" (click)="supprimer(s)">Supprimer</button>
              </div></td>
            </tr>
          } @empty { <tr><td colspan="6" class="vide">{{ messageVide() }}</td></tr> }
        </tbody>
      </table>
    </div>

    <app-modal [ouvert]="!!edition()" [titre]="edition()?.id ? 'Modifier la salle' : 'Ajouter une salle'" (fermer)="edition.set(null)">
      @if (edition(); as e) {
        <form (ngSubmit)="enregistrer(e)" #f="ngForm">
          <label class="champ">Nom <input name="name" [(ngModel)]="e.salle.name" required pattern=".*\\S.*" maxlength="255"></label>
          <label class="champ">Type
            <select name="spaceType" [(ngModel)]="e.salle.spaceType">
              @for (o of optionsType; track o[0]) { <option [value]="o[0]">{{ o[1] }}</option> }
            </select></label>
          <label class="champ">Nombre de places <input name="capacity" type="number" min="1" step="1" [(ngModel)]="e.salle.capacity" required></label>
          <label class="champ">Ambiance
            <select name="noiseLevel" [(ngModel)]="e.salle.noiseLevel">
              @for (o of optionsBruit; track o[0]) { <option [value]="o[0]">{{ o[1] }}</option> }
            </select></label>
          <label class="champ">Statut
            <select name="status" [(ngModel)]="e.salle.status">
              @for (o of optionsStatut; track o[0]) { <option [value]="o[0]">{{ o[1] }}</option> }
            </select></label>
          <label class="champ">Ouverture <input name="openingTime" type="time" [(ngModel)]="e.salle.openingTime" required></label>
          <label class="champ">Fermeture <input name="closingTime" type="time" [(ngModel)]="e.salle.closingTime" required></label>
          @if (horairesInvalides(e.salle)) { <p class="alerte" role="alert">L'heure de fermeture doit être après l'ouverture.</p> }
          <label class="champ">Bloc <input name="block" [(ngModel)]="e.salle.location.block" required maxlength="255"></label>
          <label class="champ">Étage <input name="floor" type="number" step="1" [(ngModel)]="e.salle.location.floor" required></label>
          <label class="champ">Numéro de salle <input name="roomName" [(ngModel)]="e.salle.location.roomName" required maxlength="255"></label>
          <label class="champ">Description <textarea name="description" rows="3" [(ngModel)]="e.salle.description" maxlength="1000"></textarea></label>
          @if (equipements().length) {
            <fieldset style="border: 0; padding: 0; margin: 0 0 14px">
              <legend><b>Équipements</b></legend>
              @for (q of equipements(); track q.id) {
                <label style="display: flex; align-items: center; gap: 8px; margin-top: 6px">
                  <input type="checkbox" style="width: auto" [checked]="e.salle.equipmentIds.includes(q.id)" (change)="basculer(e.salle, q.id)"> {{ q.name }}</label>
              }
            </fieldset>
          }
          <div class="boutons"><button type="submit" [disabled]="f.invalid || horairesInvalides(e.salle) || envoi()">Enregistrer</button></div>
        </form>
      }
    </app-modal>
  `
})
export class AdminSallesPage {
  private api = inject(RoomReservationApi);
  private ui = inject(Ui);

  types = LIBELLES_TYPE;
  statuts = LIBELLES_STATUT_SALLE;
  optionsType = Object.entries(LIBELLES_TYPE);
  optionsBruit = Object.entries(LIBELLES_BRUIT);
  optionsStatut = Object.entries(LIBELLES_STATUT_SALLE);

  salles = signal<StudySpace[]>([]);
  equipements = signal<Equipment[]>([]);
  recherche = signal('');
  messageVide = signal('Chargement des salles…');
  edition = signal<Edition | null>(null);
  envoi = signal(false);
  visibles = computed(() => {
    const q = this.recherche().trim().toLowerCase();
    return this.salles().filter(s =>
      `${s.name} ${s.location.block} ${s.location.roomName}`.toLowerCase().includes(q));
  });

  constructor() {
    this.charger();
    this.api.equipements().subscribe({ next: q => this.equipements.set(q), error: () => {} });
  }

  // Les erreurs du backend sont affichees par l'intercepteur commun (core/erreurs.ts).
  charger() {
    this.api.salles().subscribe({
      next: s => { this.salles.set(s); this.messageVide.set('Aucune salle.'); },
      error: () => this.messageVide.set('Impossible de charger les salles.')
    });
  }

  nouvelle() {
    this.edition.set({
      id: null,
      salle: {
        name: '', capacity: 10, spaceType: 'CLASSROOM', noiseLevel: 'SILENT', status: 'ACTIVE',
        openingTime: '08:00', closingTime: '20:00', description: '',
        location: { block: '', floor: 0, roomName: '' }, equipmentIds: []
      }
    });
  }

  modifier(s: StudySpace) {
    const { id, equipments, location, ...champs } = s;
    this.edition.set({
      id,
      salle: {
        ...champs, location: { ...location }, equipmentIds: equipments.map(q => q.id),
        openingTime: s.openingTime.slice(0, 5), closingTime: s.closingTime.slice(0, 5)
      }
    });
  }

  basculer(salle: StudySpaceRequest, id: number) {
    salle.equipmentIds = salle.equipmentIds.includes(id)
      ? salle.equipmentIds.filter(x => x !== id)
      : [...salle.equipmentIds, id];
  }

  horairesInvalides(s: StudySpaceRequest): boolean {
    return !!s.openingTime && !!s.closingTime && s.openingTime >= s.closingTime;
  }

  enregistrer(e: Edition) {
    this.envoi.set(true);
    const requete = e.id === null ? this.api.creerSalle(e.salle) : this.api.modifierSalle(e.id, e.salle);
    requete.subscribe({
      next: () => {
        this.envoi.set(false);
        this.edition.set(null);
        this.ui.toast(e.id === null ? 'Salle ajoutée' : 'Salle mise à jour');
        this.charger();
      },
      error: () => this.envoi.set(false)
    });
  }

  async supprimer(s: StudySpace) {
    if (!await this.ui.confirmer(`Supprimer la salle ${s.name} ?`, 'Supprimer')) return;
    this.api.supprimerSalle(s.id).subscribe({
      next: () => { this.ui.toast('Salle supprimée'); this.charger(); },
      error: () => {}
    });
  }
}
