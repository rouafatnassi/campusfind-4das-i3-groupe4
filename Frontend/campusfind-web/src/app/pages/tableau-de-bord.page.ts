import { Component, computed, effect, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { Adhesion, Api, GroupeVue, SeanceVue } from '../core/api';
import { Ui } from '../core/ui';
import { Badge } from '../components/badge';
import { Avatar } from '../components/avatar';
import { SeanceCard } from '../components/seance-card';
import { Icone } from '../components/icone';
import { SERVICES } from '../core/services';
import { estPasse, nomAffiche } from '../core/labels';

interface Demande { groupe: GroupeVue; adhesion: Adhesion; }

@Component({
  selector: 'app-tableau-de-bord',
  host: { class: 'ms5' },   // widgets Study Community a la couleur du service
  imports: [RouterLink, Badge, Avatar, SeanceCard, Icone],
  template: `
    <div class="entete">
      <div>
        <h1>Bonjour {{ prenom() }}</h1>
        <p>Voici ce qui vous attend aujourd'hui sur le campus.</p>
      </div>
    </div>

    <!-- Acces rapide aux services (registre commun core/services.ts) -->
    <div class="acces">
      @for (s of services; track s.code) {
        <a [routerLink]="s.route" [class]="'acces-service ' + s.code">
          <span class="acces-icone"><app-icone [nom]="s.icone" [taille]="22" /></span>
          <span class="acces-nom">{{ s.nom }}</span>
          <small class="muet">{{ s.disponible ? 'Ouvrir' : 'Bientôt disponible' }}</small>
        </a>
      }
    </div>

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
  `,
  styles: [`
    .acces { display: grid; grid-template-columns: repeat(auto-fit, minmax(128px, 1fr)); gap: 10px; margin-bottom: 36px; }
    .acces-service { display: flex; flex-direction: column; gap: 6px; padding: 14px; background: var(--surface); border: 1px solid var(--bord);
                     border-top: 3px solid var(--service); border-radius: var(--rayon); color: var(--encre); font-weight: 700; }
    .acces-service small { font-weight: 400; margin-top: auto; }
    .acces-service:hover { text-decoration: none; border-color: var(--bord-fort); background: var(--service-clair); }
    .acces-icone { color: var(--service); display: inline-flex; }
    .acces-nom { line-height: 1.25; }
    .titre-module { display: flex; align-items: center; gap: 10px; font-size: 21px; margin-bottom: 16px; }
  `]
})
export class TableauDeBordPage {
  api = inject(Api);
  private ui = inject(Ui);
  private router = inject(Router);
  nom = nomAffiche;
  services = SERVICES;

  groupes = signal<GroupeVue[]>([]);
  seances = signal<SeanceVue[]>([]);
  demandes = signal<Demande[]>([]);

  mesGroupes = computed(() => this.groupes().filter(v => v.monStatut === 'ACTIVE'));
  disponibles = computed(() => this.groupes().filter(v => !v.monStatut));
  aVenir = computed(() => this.seances().filter(sv => !estPasse(sv.seance.fin)
    && (sv.seance.statut === 'CONFIRMED' || sv.seance.statut === 'PENDING_ROOM')));
  prenom = computed(() => nomAffiche(this.api.etudiant()).split(' ')[0]);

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
