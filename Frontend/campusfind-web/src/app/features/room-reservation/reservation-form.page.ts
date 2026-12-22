import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RoomReservationApi } from './room-reservation.api';
import { LIBELLES_TYPE, StudySpace } from './room-reservation.models';
import { Ui } from '../../core/ui';
import { Icone } from '../../components/icone';

@Component({
  selector: 'app-rr-reservation-form',
  standalone: true,
  styleUrl: './room-reservation.scss',
  imports: [FormsModule, RouterLink, Icone],
  template: `
    <div class="rr-module">
      <a class="retour" routerLink="/app/reservations/salles">← Retour aux salles</a>

      <header class="rr-heading">
        <div class="rr-heading-icon"><app-icone nom="calendrier" [taille]="26" /></div>
        <div class="rr-heading-text">
          <h1>Réserver une salle</h1>
          <p>Choisissez un créneau dans les horaires d'ouverture de la salle.</p>
        </div>
      </header>

      @if (chargement()) {
        <div class="carte vide">Chargement des salles…</div>
      } @else {
        <form class="rr-form-card" (ngSubmit)="envoyer()" #f="ngForm">
          <div class="rr-form-grid">
            <div>
              @if (!idEtudiant()) {
                <label class="champ">ID étudiant (User Management)
                  <input type="number" min="1" name="idSaisi" [(ngModel)]="idSaisi" required placeholder="ex. 1">
                  <small class="aide">Aucun identifiant numérique trouvé dans la session : il sera mémorisé sur ce navigateur.</small>
                </label>
              }

              <label class="champ">Salle
                <select name="salle" [ngModel]="salleId()" (ngModelChange)="salleId.set(+$event)" required>
                  <option [ngValue]="0" disabled>— Choisir une salle —</option>
                  @for (s of sallesActives(); track s.id) {
                    <option [ngValue]="s.id">{{ s.name }} · {{ s.capacity }} places</option>
                  }
                </select>
              </label>

              <label class="champ">Date
                <input type="date" name="date" [(ngModel)]="date" [min]="aujourdhui" required>
              </label>

              <div class="rr-row">
                <label class="champ">Heure de début
                  <input type="time" name="debut" [(ngModel)]="debut" required>
                </label>
                <label class="champ">Heure de fin
                  <input type="time" name="fin" [(ngModel)]="fin" required>
                </label>
              </div>

              <label class="champ">Nombre de participants
                <input type="number" name="participants" [(ngModel)]="participants" min="1" [max]="salle()?.capacity ?? 999" required>
              </label>
            </div>

            <aside class="rr-summary">
              @if (salle(); as s) {
                <h2>{{ s.name }}</h2>
                <p class="rr-meta">⌖ Bloc {{ s.location.block }} · Étage {{ s.location.floor }} · {{ s.location.roomName }}</p>
                <p class="rr-meta">▦ {{ type(s.spaceType) }} · {{ s.capacity }} places</p>
                <p class="rr-meta">◷ Ouverte de {{ heure(s.openingTime) }} à {{ heure(s.closingTime) }}</p>
              } @else {
                <p class="rr-meta">Sélectionnez une salle pour voir ses informations.</p>
              }
            </aside>
          </div>

          @if (erreur()) { <div class="carte alerte rr-form-error">{{ erreur() }}</div> }

          <div class="rr-form-actions">
            <a class="rr-btn rr-outline" routerLink="/app/reservations/salles">Annuler</a>
            <button class="rr-btn rr-primary" type="submit" [disabled]="envoi()">
              {{ envoi() ? 'Réservation…' : 'Confirmer la réservation' }}
            </button>
          </div>
        </form>
      }
    </div>
  `
})
export class ReservationFormPage implements OnInit {
  private api = inject(RoomReservationApi);
  private ui = inject(Ui);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  salles = signal<StudySpace[]>([]);
  salleId = signal(0);
  salle = computed(() => this.salles().find(s => s.id === this.salleId()) ?? null);
  sallesActives = computed(() => this.salles().filter(s => s.status === 'ACTIVE' || s.id === this.salleId()));
  idEtudiant = signal<string | null>(null);

  chargement = signal(true);
  envoi = signal(false);
  erreur = signal('');

  aujourdhui = dateLocale(new Date());
  date = this.aujourdhui;
  debut = '';
  fin = '';
  participants = 1;
  idSaisi: number | null = null;

  ngOnInit(): void {
    this.idEtudiant.set(this.api.idEtudiantConnecte());
    const demande = Number(this.route.snapshot.queryParamMap.get('salle'));
    this.api.salles().subscribe({
      next: data => {
        this.salles.set(data ?? []);
        if (demande && this.salles().some(s => s.id === demande)) this.salleId.set(demande);
        else if (demande) this.erreur.set('La salle demandée est introuvable. Choisissez-en une autre.');
        this.chargement.set(false);
      },
      error: e => { this.erreur.set(this.api.messageErreur(e, 'salle')); this.chargement.set(false); }
    });
  }

  envoyer(): void {
    this.erreur.set('');
    const probleme = this.valider();
    if (probleme) { this.erreur.set(probleme); return; }

    if (!this.idEtudiant()) {
      if (!this.api.definirIdEtudiant(this.idSaisi ?? '')) { this.erreur.set('ID étudiant invalide : entier positif attendu.'); return; }
      this.idEtudiant.set(this.api.idEtudiantConnecte());
    }

    this.envoi.set(true);
    this.api.reserver({
      studentId: this.idEtudiant()!,
      reservationDate: this.date,
      startTime: avecSecondes(this.debut),
      endTime: avecSecondes(this.fin),
      attendeeCount: Number(this.participants),
      studySpaceId: this.salleId()
    }).subscribe({
      next: () => {
        this.envoi.set(false);
        this.ui.toast('Réservation confirmée');
        this.router.navigate(['/app/reservations/miennes']);
      },
      error: e => { this.envoi.set(false); this.erreur.set(this.api.messageErreur(e)); }
    });
  }

  /** Validation cote client (le backend reste la reference). */
  private valider(): string {
    const s = this.salle();
    if (!s) return 'Choisissez une salle.';
    if (s.status !== 'ACTIVE') return 'Cette salle n\'est pas réservable actuellement.';
    if (!this.date) return 'Choisissez une date.';
    if (this.date < this.aujourdhui) return 'La date ne peut pas être dans le passé.';
    if (!this.debut || !this.fin) return 'Indiquez l\'heure de début et l\'heure de fin.';
    const debut = avecSecondes(this.debut), fin = avecSecondes(this.fin);
    if (fin <= debut) return 'L\'heure de fin doit être après l\'heure de début.';
    if (s.openingTime && debut < s.openingTime) return `La salle ouvre à ${this.heure(s.openingTime)}.`;
    if (s.closingTime && fin > s.closingTime) return `La salle ferme à ${this.heure(s.closingTime)}.`;
    if (this.date === this.aujourdhui && debut < avecSecondes(new Date().toTimeString().slice(0, 5)))
      return 'Ce créneau est déjà commencé.';
    const n = Number(this.participants);
    if (!Number.isInteger(n) || n < 1) return 'Le nombre de participants doit être au moins 1.';
    if (n > s.capacity) return `Cette salle accueille au maximum ${s.capacity} personnes.`;
    return '';
  }

  type(v: string) { return (LIBELLES_TYPE as Record<string, string>)[v] ?? v; }
  heure(v: string) { return v ? v.slice(0, 5) : ''; }
}

function avecSecondes(h: string): string {
  return h.length === 5 ? `${h}:00` : h;
}

function dateLocale(d: Date): string {
  const p = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
}
