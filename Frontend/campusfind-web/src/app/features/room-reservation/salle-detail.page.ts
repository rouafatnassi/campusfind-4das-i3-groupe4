import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { RoomReservationApi } from './room-reservation.api';
import { LIBELLES_BRUIT, LIBELLES_STATUT_SALLE, LIBELLES_TYPE, StudySpace } from './room-reservation.models';

@Component({
  selector: 'app-rr-salle-detail',
  standalone: true,
  styleUrl: './room-reservation.scss',
  imports: [RouterLink],
  template: `
    <div class="rr-module">
      <a class="retour" routerLink="/app/reservations/salles">← Retour aux salles</a>

      @if (chargement()) {
        <div class="carte vide">Chargement de la salle…</div>
      } @else if (salle(); as s) {
        <div class="rr-detail-grid">
          <article class="rr-detail-card">
            <div class="rr-detail-placeholder" [class]="'rr-detail-placeholder ' + s.spaceType">
              <span>{{ symbole(s.spaceType) }}</span>
              <small>{{ type(s.spaceType) }}</small>
            </div>
            <div class="rr-detail-content">
              <div class="rr-inline">
                <h1>{{ s.name }}</h1>
                <span class="rr-status-badge" [class]="'rr-status-badge ' + s.status">{{ statut(s.status) }}</span>
              </div>
              <p class="rr-meta">⌖ Bloc {{ s.location.block }} · Étage {{ s.location.floor }} · {{ s.location.roomName }}</p>
              <hr>
              <h2>Description</h2>
              <p>{{ s.description || 'Aucune description.' }}</p>
              <h2>Équipements</h2>
              @if (s.equipments.length) {
                <ul class="rr-equipments">
                  @for (e of s.equipments; track e.id) {
                    <li><b>{{ e.name }}</b>@if (e.description) { <small> — {{ e.description }}</small> }</li>
                  }
                </ul>
              } @else {
                <p class="rr-meta">Aucun équipement renseigné.</p>
              }
            </div>
          </article>

          <aside class="rr-info-card">
            <h2>Informations</h2>
            <div class="rr-info-grid">
              <div><small>Capacité</small><b>{{ s.capacity }} places</b></div>
              <div><small>Horaires</small><b>{{ heure(s.openingTime) }} – {{ heure(s.closingTime) }}</b></div>
              <div><small>Ambiance</small><b>{{ bruit(s.noiseLevel) }}</b></div>
            </div>
            @if (s.status === 'ACTIVE') {
              <a class="rr-btn rr-primary rr-full" routerLink="/app/reservations/reserver" [queryParams]="{ salle: s.id }">Réserver cette salle</a>
            } @else {
              <div class="rr-notice">Cette salle n'est pas réservable pour le moment ({{ statut(s.status).toLowerCase() }}).</div>
            }
          </aside>
        </div>
      } @else {
        <div class="carte alerte">{{ erreur() || 'Salle introuvable.' }}</div>
      }
    </div>
  `
})
export class SalleDetailPage implements OnInit {
  private api = inject(RoomReservationApi);
  private route = inject(ActivatedRoute);

  salle = signal<StudySpace | null>(null);
  chargement = signal(true);
  erreur = signal('');

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isSafeInteger(id) || id <= 0) {
      this.erreur.set('Identifiant de salle invalide.');
      this.chargement.set(false);
      return;
    }
    this.api.salle(id).subscribe({
      next: s => { this.salle.set(s); this.chargement.set(false); },
      error: e => { this.erreur.set(this.api.messageErreur(e, 'salle')); this.chargement.set(false); }
    });
  }

  type(v: string) { return (LIBELLES_TYPE as Record<string, string>)[v] ?? v; }
  bruit(v: string) { return (LIBELLES_BRUIT as Record<string, string>)[v] ?? v; }
  statut(v: string) { return (LIBELLES_STATUT_SALLE as Record<string, string>)[v] ?? v; }
  heure(v: string) { return v ? v.slice(0, 5) : ''; }
  symbole(t: string) { return ({ AMPHI: '◭', COMPUTER_LAB: '⌨', CLASSROOM: '▤' } as Record<string, string>)[t] ?? '▣'; }
}
