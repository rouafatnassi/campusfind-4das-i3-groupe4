import { Component, computed, effect, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { StudyCommunityApi } from '../study-community.api';
import { Adhesion, GroupeVue, SeanceVue } from '../study-community.models';
import { Ui } from '../../../core/ui';
import { estPasse, nomAffiche } from '../../../core/format';
import { Avatar } from '../../../components/avatar';
import { Badge } from './badge';
import { SeanceCard } from './seance-card';

interface Demande { groupe: GroupeVue; adhesion: Adhesion; }

/**
 * Widget Study Community affiche sur le tableau de bord commun (pages/tableau-de-bord.page.ts).
 * Il appartient a l'equipe MS5 : le tableau de bord ne fait que l'inclure avec <app-apercu-communaute />.
 */
@Component({
  selector: 'app-apercu-communaute',
  host: { class: 'ms5' },   // couleur du service
  imports: [RouterLink, Badge, Avatar, SeanceCard],
  styleUrl: '../study-community.scss',
  template: `
    <h2 class="titre-module"><span class="point-service"></span> Study Community</h2>
    <div class="stats">
      <div class="carte stat"><b>{{ mesGroupes().length }}</b><span>groupes dont je suis membre</span></div>
      <div class="carte stat"><b>{{ aVenir().length }}</b><span>séances à venir</span></div>
      <div class="carte stat"><b>{{ demandes().length }}</b><span>demandes à traiter</span></div>
      <div class="carte stat"><b>{{ disponibles().length }}</b><span>groupes à découvrir</span></div>
    </div>

    <div class="colonnes">
      <section>
        <div class="entete-section"><h2>Prochaines séances</h2><a routerLink="/app/communaute/seances">Tout voir</a></div>
        @for (sv of aVenir().slice(0, 4); track sv.seance.id) {
          <app-seance-card [sv]="sv" [nomGroupe]="nomGroupe(sv.seance.groupeId)"
            (inscrire)="action(api.inscrire(sv.seance.id), 'Inscription enregistrée')"
            (desinscrire)="action(api.desinscrire(sv.seance.id), 'Désinscription enregistrée')"
            (details)="ouvrir(sv.seance.groupeId)" />
        } @empty { <div class="carte vide">Aucune séance à venir dans vos groupes.</div> }
      </section>

      <section>
        @if (demandes().length) {
          <h2>Demandes d'adhésion</h2>
          <div class="carte">
            @for (d of demandes(); track d.adhesion.id) {
              <div class="membre">
                <app-avatar [id]="d.adhesion.etudiantId" [taille]="30" />
                <div class="membre-info"><b>{{ nom(d.adhesion.etudiantId) }}</b><small class="muet">{{ d.groupe.groupe.nom }}</small></div>
                <button class="petit" (click)="decider(d, true)">Accepter</button>
                <button class="sec petit" (click)="decider(d, false)">Refuser</button>
              </div>
            }
          </div>
        }

        <h2>Mes groupes</h2>
        <div class="carte">
          @for (v of mesGroupes(); track v.groupe.id) {
            <a class="ligne-groupe" [routerLink]="['/app/communaute/groupes', v.groupe.id]">
              <span><b>{{ v.groupe.nom }}</b><small class="muet">{{ v.membresActifs }}/{{ v.groupe.capaciteMax }} membres</small></span>
              <app-badge [valeur]="v.monRole" />
            </a>
          } @empty { <p class="muet">Vous n'êtes membre d'aucun groupe. <a routerLink="/app/communaute/groupes">Rejoindre un groupe</a></p> }
        </div>
      </section>
    </div>
  `
})
export class ApercuCommunaute {
  api = inject(StudyCommunityApi);
  private ui = inject(Ui);
  private router = inject(Router);
  nom = nomAffiche;

  groupes = signal<GroupeVue[]>([]);
  seances = signal<SeanceVue[]>([]);
  demandes = signal<Demande[]>([]);

  mesGroupes = computed(() => this.groupes().filter(v => v.monStatut === 'ACTIVE'));
  disponibles = computed(() => this.groupes().filter(v => !v.monStatut));
  aVenir = computed(() => this.seances().filter(sv => !estPasse(sv.seance.fin)
      && (sv.seance.statut === 'CONFIRMED' || sv.seance.statut === 'PENDING_ROOM')));

  constructor() {
    effect(() => { this.api.etudiant(); this.charger(); });
  }

  charger() {
    this.api.mesSeances().subscribe({ next: l => this.seances.set(l), error: () => {} });
    this.api.groupes().subscribe({
      next: l => {
        this.groupes.set(l);
        // Demandes en attente des groupes que je gere
        this.demandes.set([]);
        l.filter(v => v.monStatut === 'ACTIVE' && (v.monRole === 'PROPRIETAIRE' || v.monRole === 'MODERATEUR'))
            .forEach(v => this.api.membres(v.groupe.id).subscribe({
              next: ms => this.demandes.update(d => [...d, ...ms.filter(a => a.statut === 'EN_ATTENTE').map(a => ({ groupe: v, adhesion: a }))]),
              error: () => {}
            }));
      },
      error: () => {}
    });
  }

  nomGroupe(id: number) { return this.groupes().find(v => v.groupe.id === id)?.groupe.nom ?? ''; }
  ouvrir(id: number) { this.router.navigate(['/app/communaute/groupes', id]); }

  action(obs: Observable<unknown>, succes: string) {
    obs.subscribe({ next: () => { this.ui.toast(succes); this.charger(); }, error: () => {} });
  }
  decider(d: Demande, accepter: boolean) {
    this.action(this.api.decider(d.groupe.groupe.id, d.adhesion.id, accepter), accepter ? 'Demande acceptée' : 'Demande refusée');
  }
}