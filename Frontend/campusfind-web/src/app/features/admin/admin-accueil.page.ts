import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of } from 'rxjs';
import { AdminApi, Compte } from './admin.api';

@Component({
  selector: 'app-admin-accueil',
  imports: [RouterLink],
  template: `
    <div class="entete"><div><h1>Administration</h1><p>Vue d'ensemble des comptes.</p></div>
      <div class="boutons-ligne" style="margin: 0;">
        <a class="bouton sec" routerLink="/admin/signalements">Gérer les signalements</a>
        <a class="bouton" routerLink="/admin/utilisateurs">Gérer les utilisateurs</a>
      </div></div>
    <div class="stats">
      @for (s of stats(); track s.libelle) { <div class="carte stat"><b>{{ s.valeur }}</b><span>{{ s.libelle }}</span></div> }
    </div>
  `
})
export class AdminAccueilPage {
  private comptes = toSignal(inject(AdminApi).lister().pipe(catchError(() => of(null))));
  stats = computed(() => {
    const c = this.comptes();
    const n = (f: (x: Compte) => boolean) => c ? c.filter(f).length : '–';
    return [
      { libelle: 'Comptes', valeur: n(() => true) },
      { libelle: 'Actifs', valeur: n(x => x.status === 'ACTIVE') },
      { libelle: 'Suspendus ou inactifs', valeur: n(x => x.status !== 'ACTIVE') },
      { libelle: 'Administrateurs', valeur: n(x => x.role === 'ADMIN') }
    ];
  });
}
