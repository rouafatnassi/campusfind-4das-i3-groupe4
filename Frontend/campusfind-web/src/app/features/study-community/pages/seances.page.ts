import { Component, computed, effect, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { StudyCommunityApi } from '../study-community.api';
import { GroupeVue, SeanceVue } from '../study-community.models';
import { Ui } from '../../../core/ui';
import { SeanceCard } from '../components/seance-card';
import { estPasse } from '../../../core/format';

type Filtre = 'avenir' | 'inscrit' | 'passees' | 'toutes';

/** Toutes les seances des groupes dont l'etudiant est membre. */
@Component({
  selector: 'app-seances',
  imports: [RouterLink, SeanceCard],
  styleUrl: '../study-community.scss',
  template: `
    <div class="entete">
      <div>
        <h1>Mes séances</h1>
        <p class="muet">Les séances de révision de tous vos groupes.</p>
      </div>
    </div>

    <div class="barre-filtres">
      <div class="segments">
        <button [class.on]="filtre() === 'avenir'" (click)="filtre.set('avenir')">À venir</button>
        <button [class.on]="filtre() === 'inscrit'" (click)="filtre.set('inscrit')">Où je suis inscrit(e)</button>
        <button [class.on]="filtre() === 'passees'" (click)="filtre.set('passees')">Passées / annulées</button>
        <button [class.on]="filtre() === 'toutes'" (click)="filtre.set('toutes')">Toutes</button>
      </div>
    </div>

    @for (sv of visibles(); track sv.seance.id) {
      <app-seance-card [sv]="sv" [nomGroupe]="nomGroupe(sv.seance.groupeId)"
                       (inscrire)="action(api.inscrire(sv.seance.id), 'Inscription enregistrée')"
                       (desinscrire)="action(api.desinscrire(sv.seance.id), 'Désinscription enregistrée')"
                       (details)="router.navigate(['/app/communaute/groupes', sv.seance.groupeId])" />
    } @empty {
      <div class="carte vide">Aucune séance ici. Planifiez-en une depuis la page d'un <a routerLink="/app/communaute/groupes">groupe</a>.</div>
    }
  `
})
export class SeancesPage {
  api = inject(StudyCommunityApi);
  router = inject(Router);
  private ui = inject(Ui);

  seances = signal<SeanceVue[]>([]);
  groupes = signal<GroupeVue[]>([]);
  filtre = signal<Filtre>('avenir');

  visibles = computed(() => {
    const l = this.seances();
    switch (this.filtre()) {
      case 'avenir': return l.filter(sv => !estPasse(sv.seance.fin) && sv.seance.statut !== 'CANCELLED' && sv.seance.statut !== 'COMPLETED');
      case 'inscrit': return l.filter(sv => sv.maParticipation === 'INSCRIT' || sv.maParticipation === 'PRESENT');
      case 'passees': return l.filter(sv => estPasse(sv.seance.fin) || sv.seance.statut === 'CANCELLED' || sv.seance.statut === 'COMPLETED');
      default: return l;
    }
  });

  constructor() {
    effect(() => { this.api.etudiant(); this.charger(); });
  }

  charger() {
    this.api.mesSeances().subscribe({ next: l => this.seances.set(l), error: () => {} });
    this.api.groupes('', true).subscribe({ next: l => this.groupes.set(l), error: () => {} });
  }

  nomGroupe(id: number) { return this.groupes().find(v => v.groupe.id === id)?.groupe.nom ?? 'Groupe #' + id; }

  action(obs: Observable<unknown>, succes: string) {
    obs.subscribe({ next: () => { this.ui.toast(succes); this.charger(); }, error: () => {} });
  }
}