import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RoomReservationApi } from './room-reservation.api';
import { LIBELLES_BRUIT, LIBELLES_STATUT_SALLE, LIBELLES_TYPE, StudySpace } from './room-reservation.models';
import { Icone } from '../../components/icone';

@Component({
  selector: 'app-rr-salles',
  standalone: true,
  styleUrl: './room-reservation.scss',
  imports: [FormsModule, RouterLink, Icone],
  template: `
    <div class="rr-module">

      <header class="rr-heading">
        <div class="rr-heading-icon"><app-icone nom="porte" [taille]="27" /></div>
        <div class="rr-heading-text">
          <h1>Salles d'étude</h1>
          <p>Trouvez une salle libre et réservez-la pour travailler seul ou en groupe.</p>
        </div>
        <a class="rr-btn rr-outline" routerLink="/app/reservations/miennes">Mes réservations</a>
      </header>

      <section class="rr-filters">
        <label class="rr-search">
          <app-icone nom="loupe" />
          <input [(ngModel)]="recherche" placeholder="Rechercher une salle, un bloc…" aria-label="Rechercher une salle">
        </label>
        <label>Type
          <select [(ngModel)]="typeFiltre">
            <option value="">Tous</option>
            @for (t of types; track t.value) { <option [value]="t.value">{{ t.label }}</option> }
          </select>
        </label>
        <label>Ambiance
          <select [(ngModel)]="bruitFiltre">
            <option value="">Toutes</option>
            @for (b of bruits; track b.value) { <option [value]="b.value">{{ b.label }}</option> }
          </select>
        </label>
        <label>Places min.
          <input type="number" min="1" [(ngModel)]="capaciteMin" placeholder="—">
        </label>
        <label class="rr-check">
          <input type="checkbox" [(ngModel)]="activesSeulement"> Disponibles uniquement
        </label>
      </section>

      @if (chargement()) {
        <div class="carte vide">Chargement des salles…</div>
      } @else if (erreur()) {
        <div class="carte alerte">{{ erreur() }} <button class="rr-btn rr-outline" (click)="charger()">Réessayer</button></div>
      } @else {
        <section class="rr-grid">
          @for (s of sallesFiltrees(); track s.id) {
            <article class="rr-card">
              <div class="rr-card-visual" [class]="'rr-card-visual ' + s.spaceType">
                <span class="rr-status-badge" [class]="'rr-status-badge ' + s.status">{{ statut(s.status) }}</span>
                <span class="rr-visual-symbol">{{ symbole(s.spaceType) }}</span>
              </div>
              <div class="rr-card-body">
                <h2>{{ s.name }}</h2>
                <p class="rr-meta">⌖ Bloc {{ s.location.block }} · Étage {{ s.location.floor }} · {{ s.location.roomName }}</p>
                <p class="rr-meta">▦ {{ type(s.spaceType) }} · {{ s.capacity }} places</p>
                <p class="rr-meta">◷ {{ heure(s.openingTime) }} – {{ heure(s.closingTime) }} · {{ bruit(s.noiseLevel) }}</p>
                <div class="rr-card-actions">
                  <a class="rr-btn rr-outline" [routerLink]="['/app/reservations/salles', s.id]">Voir détails</a>
                  @if (s.status === 'ACTIVE') {
                    <a class="rr-btn rr-primary" routerLink="/app/reservations/reserver" [queryParams]="{ salle: s.id }">Réserver</a>
                  } @else {
                    <button class="rr-btn rr-primary" disabled title="Salle non réservable">Réserver</button>
                  }
                </div>
              </div>
            </article>
          } @empty {
            <div class="carte vide rr-empty">Aucune salle ne correspond à votre recherche.</div>
          }
        </section>
      }
    </div>
  `
})
export class SallesPage implements OnInit {
  private api = inject(RoomReservationApi);

  salles = signal<StudySpace[]>([]);
  chargement = signal(true);
  erreur = signal('');

  recherche = '';
  typeFiltre = '';
  bruitFiltre = '';
  capaciteMin: number | null = null;
  activesSeulement = false;

  types = Object.entries(LIBELLES_TYPE).map(([value, label]) => ({ value, label }));
  bruits = Object.entries(LIBELLES_BRUIT).map(([value, label]) => ({ value, label }));

  ngOnInit(): void { this.charger(); }

  charger(): void {
    this.chargement.set(true);
    this.erreur.set('');
    this.api.salles().subscribe({
      next: data => { this.salles.set(data ?? []); this.chargement.set(false); },
      error: e => { this.erreur.set(this.api.messageErreur(e, 'salle')); this.chargement.set(false); }
    });
  }

  sallesFiltrees(): StudySpace[] {
    const q = this.recherche.trim().toLocaleLowerCase('fr');
    const min = Number(this.capaciteMin) || 0;
    return this.salles().filter(s =>
      (!q || `${s.name} ${s.description ?? ''} ${s.location.block ?? ''} ${s.location.roomName ?? ''}`
        .toLocaleLowerCase('fr').includes(q)) &&
      (!this.typeFiltre || s.spaceType === this.typeFiltre) &&
      (!this.bruitFiltre || s.noiseLevel === this.bruitFiltre) &&
      (!min || s.capacity >= min) &&
      (!this.activesSeulement || s.status === 'ACTIVE')
    );
  }

  type(v: string) { return (LIBELLES_TYPE as Record<string, string>)[v] ?? v; }
  bruit(v: string) { return (LIBELLES_BRUIT as Record<string, string>)[v] ?? v; }
  statut(v: string) { return (LIBELLES_STATUT_SALLE as Record<string, string>)[v] ?? v; }
  heure(v: string) { return v ? v.slice(0, 5) : ''; }
  symbole(t: string) { return ({ AMPHI: '◭', COMPUTER_LAB: '⌨', CLASSROOM: '▤' } as Record<string, string>)[t] ?? '▣'; }
}
