import { Component, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SeanceVue } from '../study-community.models';
import { Badge } from './badge';
import { heure, jour, mois, estPasse } from '../../../core/format';

/** Carte d'une SeanceRevision (utilisee dans la page du groupe et dans "Mes seances"). */
@Component({
  selector: 'app-seance-card',
  imports: [Badge, RouterLink],
  styleUrl: '../study-community.scss',
  template: `
    @let s = sv().seance;
    <article class="seance" [class.passee]="passee(s.fin) || s.statut === 'CANCELLED'">
      <div class="date-bloc"><b>{{ jour(s.debut) }}</b><span>{{ mois(s.debut) }}</span></div>
      <div class="seance-corps">
        <div class="seance-titre">
          <h4>{{ s.titre }}</h4>
          <app-badge [valeur]="s.statut" />
          <app-badge [valeur]="s.mode" />
        </div>
        <p class="muet">
          {{ heure(s.debut) }} – {{ heure(s.fin) }}
          @if (nomGroupe()) { · <a [routerLink]="['/app/communaute/groupes', s.groupeId]">{{ nomGroupe() }}</a> }
          @if (s.espaceId) { · Salle {{ s.espaceId }} @if (s.reservationId) { (réservation n°{{ s.reservationId }}) } }
          @if (s.lienVisio) { · <a [href]="s.lienVisio" target="_blank" rel="noopener">Lien visio</a> }
        </p>
        <div class="jauge-ligne">
          <div class="jauge"><span [style.width.%]="100 * sv().inscrits / s.capaciteMax"></span></div>
          <small>{{ sv().inscrits }}/{{ s.capaciteMax }} inscrits</small>
          @if (sv().maParticipation) { <app-badge [valeur]="sv().maParticipation" /> }
        </div>
      </div>
      <div class="seance-actions">
        @if (sv().maParticipation === 'INSCRIT' && s.statut === 'CONFIRMED' && !passee(s.debut)) {
          <button class="sec" (click)="desinscrire.emit()">Se désinscrire</button>
        } @else if (s.statut === 'CONFIRMED' && !passee(s.debut) && (!sv().maParticipation || sv().maParticipation === 'ANNULE')) {
          <button (click)="inscrire.emit()" [disabled]="sv().inscrits >= s.capaciteMax">
            {{ sv().inscrits >= s.capaciteMax ? 'Complète' : "S'inscrire" }}
          </button>
        }
        <button class="sec" (click)="details.emit()">Détails</button>
      </div>
    </article>
  `
})
export class SeanceCard {
  sv = input.required<SeanceVue>();
  nomGroupe = input<string>('');
  inscrire = output<void>();
  desinscrire = output<void>();
  details = output<void>();
  jour = jour; mois = mois; heure = heure; passee = estPasse;
}