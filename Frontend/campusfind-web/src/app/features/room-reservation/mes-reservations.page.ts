import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { catchError, forkJoin, of } from 'rxjs';
import { RoomReservationApi } from './room-reservation.api';
import { LIBELLES_STATUT_RESERVATION, Reservation, StudySpace } from './room-reservation.models';
import { Ui } from '../../core/ui';

type Onglet = 'avenir' | 'passees' | 'annulees';

@Component({
  selector: 'app-rr-mes-reservations',
  standalone: true,
  styleUrl: './room-reservation.scss',
  imports: [RouterLink, FormsModule],
  template: `
    <div class="rr-module">
      <header class="rr-heading simple">
        <div><h1>Mes réservations</h1><p>Retrouvez et gérez vos réservations de salles.</p></div>
        <a class="rr-btn rr-primary" routerLink="/app/reservations/reserver">＋ Nouvelle réservation</a>
      </header>

      @if (!idEtudiant()) {
        <form class="rr-form-card rr-id-card" (ngSubmit)="enregistrerId()">
          <p>Aucun identifiant numérique User Management n'est associé à votre session.</p>
          <label class="champ">ID étudiant
            <input type="number" min="1" name="idSaisi" [(ngModel)]="idSaisi" required placeholder="ex. 1">
          </label>
          <button class="rr-btn rr-primary" type="submit">Afficher mes réservations</button>
        </form>
      } @else {
        <div class="rr-tabs">
          <button [class.active]="onglet() === 'avenir'" (click)="onglet.set('avenir')">À venir <span>{{ aVenir().length }}</span></button>
          <button [class.active]="onglet() === 'passees'" (click)="onglet.set('passees')">Passées <span>{{ passees().length }}</span></button>
          <button [class.active]="onglet() === 'annulees'" (click)="onglet.set('annulees')">Annulées <span>{{ annulees().length }}</span></button>
        </div>

        @if (chargement()) {
          <div class="carte vide">Chargement…</div>
        } @else if (erreur()) {
          <div class="carte alerte">{{ erreur() }} <button class="rr-btn rr-outline" (click)="charger()">Réessayer</button></div>
        } @else {
          <section class="rr-own-list">
            @for (r of affichees(); track r.id) {
              <article class="rr-own-card">
                <div class="rr-own-symbol">
                  <b>{{ jour(r.reservationDate) }}</b><small>{{ mois(r.reservationDate) }}</small>
                </div>
                <div class="rr-own-info">
                  <b>{{ nomSalle(r.studySpaceId) }}</b>
                  <small>{{ dateLongue(r.reservationDate) }} · {{ heure(r.startTime) }} – {{ heure(r.endTime) }}</small>
                  <small>{{ r.attendeeCount }} participant{{ r.attendeeCount > 1 ? 's' : '' }}
                    @if (r.cancelledAt) { · annulée le {{ dateCourte(r.cancelledAt) }} }</small>
                </div>
                <span class="rr-status-badge" [class]="'rr-status-badge ' + r.status">{{ statut(r.status) }}</span>
                <a class="rr-icon-btn" [routerLink]="['/app/reservations/salles', r.studySpaceId]" title="Voir la salle">◉</a>
                @if (annulable(r)) {
                  <button class="rr-icon-btn rr-delete" (click)="annuler(r)" [disabled]="enCours() === r.id" title="Annuler la réservation">✕</button>
                }
              </article>
            } @empty {
              <div class="carte vide">
                @switch (onglet()) {
                  @case ('avenir') { Aucune réservation à venir. <a routerLink="/app/reservations/salles">Trouver une salle</a> }
                  @case ('passees') { Aucune réservation passée. }
                  @default { Aucune réservation annulée. }
                }
              </div>
            }
          </section>
        }
      }
    </div>
  `
})
export class MesReservationsPage implements OnInit {
  private api = inject(RoomReservationApi);
  private ui = inject(Ui);

  reservations = signal<Reservation[]>([]);
  salles = signal<Map<number, StudySpace>>(new Map());
  idEtudiant = signal<string | null>(null);
  onglet = signal<Onglet>('avenir');
  chargement = signal(true);
  erreur = signal('');
  enCours = signal<number | null>(null);
  idSaisi: number | null = null;

  aVenir = computed(() => this.trier(this.reservations().filter(r => r.status === 'CONFIRMED' && !this.estPassee(r)), 1));
  passees = computed(() => this.trier(this.reservations().filter(r => r.status === 'CONFIRMED' && this.estPassee(r)), -1));
  annulees = computed(() => this.trier(this.reservations().filter(r => r.status === 'CANCELLED'), -1));
  affichees = computed(() => ({ avenir: this.aVenir(), passees: this.passees(), annulees: this.annulees() })[this.onglet()]);

  ngOnInit(): void {
    this.idEtudiant.set(this.api.idEtudiantConnecte());
    if (this.idEtudiant()) this.charger();
  }

  enregistrerId(): void {
    if (!this.api.definirIdEtudiant(this.idSaisi ?? '')) { this.ui.toast('ID étudiant invalide : entier positif attendu.', 'ko'); return; }
    this.idEtudiant.set(this.api.idEtudiantConnecte());
    this.charger();
  }

  charger(): void {
    const id = this.idEtudiant();
    if (!id) return;
    this.chargement.set(true);
    this.erreur.set('');
    forkJoin({
      reservations: this.api.mesReservations(id),
      // Les noms de salles sont un plus : un echec ici ne bloque pas la liste.
      salles: this.api.salles().pipe(catchError(() => of([] as StudySpace[])))
    }).subscribe({
      next: ({ reservations, salles }) => {
        this.reservations.set(reservations ?? []);
        this.salles.set(new Map((salles ?? []).map(s => [s.id, s])));
        this.chargement.set(false);
      },
      error: e => { this.erreur.set(this.api.messageErreur(e)); this.chargement.set(false); }
    });
  }

  annulable(r: Reservation): boolean {
    return r.status === 'CONFIRMED' && !this.estPassee(r);
  }

  async annuler(r: Reservation): Promise<void> {
    const id = this.idEtudiant();
    if (!id) return;
    const libelle = `${this.nomSalle(r.studySpaceId)} le ${this.dateLongue(r.reservationDate)} (${this.heure(r.startTime)} – ${this.heure(r.endTime)})`;
    if (!(await this.ui.confirmer(`Annuler la réservation ${libelle} ?`, 'Annuler la réservation'))) return;
    this.enCours.set(r.id);
    this.api.annuler(r.id, id).subscribe({
      next: maj => {
        this.enCours.set(null);
        this.reservations.update(l => l.map(x => x.id === r.id ? (maj ?? { ...x, status: 'CANCELLED' as const }) : x));
        this.ui.toast('Réservation annulée');
      },
      // Le toast d'erreur est affiche par l'intercepteur commun ; on recharge si l'etat a pu changer.
      error: e => { this.enCours.set(null); if (e?.status === 404 || e?.status === 409) this.charger(); }
    });
  }

  nomSalle(id: number): string { return this.salles().get(id)?.name ?? `Salle #${id}`; }
  statut(v: string) { return (LIBELLES_STATUT_RESERVATION as Record<string, string>)[v] ?? v; }
  heure(v: string) { return v ? v.slice(0, 5) : ''; }
  jour(d: string) { return d ? d.slice(8, 10) : ''; }
  mois(d: string) { return d ? this.date(d).toLocaleDateString('fr-FR', { month: 'short' }) : ''; }
  dateLongue(d: string) { return d ? this.date(d).toLocaleDateString('fr-FR', { weekday: 'short', day: 'numeric', month: 'long', year: 'numeric' }) : ''; }
  dateCourte(v: string) { return v ? new Date(v).toLocaleDateString('fr-FR') : ''; }

  private date(d: string): Date { const [y, m, j] = d.split('-').map(Number); return new Date(y, m - 1, j); }
  private fin(r: Reservation): Date {
    const [h, mi] = (r.endTime ?? '00:00').split(':').map(Number);
    const d = this.date(r.reservationDate); d.setHours(h, mi); return d;
  }
  private estPassee(r: Reservation): boolean { return this.fin(r).getTime() < Date.now(); }
  private trier(l: Reservation[], sens: 1 | -1): Reservation[] {
    return [...l].sort((a, b) => sens * (`${a.reservationDate}T${a.startTime}`).localeCompare(`${b.reservationDate}T${b.startTime}`));
  }
}
