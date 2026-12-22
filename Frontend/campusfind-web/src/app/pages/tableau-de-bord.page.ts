import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Session } from '../core/session';
import { SERVICES } from '../core/services';
import { Icone } from '../components/icone';
import { ApercuNotifications } from '../features/notifications/apercu-notifications';
import { ApercuCommunaute } from '../features/study-community/components/apercu-communaute';

/**
 * Tableau de bord commun (/app).
 * Il ne contient que l'acces rapide aux services ; chaque equipe fournit SON widget
 * dans son dossier features/<service>/ et l'ajoute ici en une ligne.
 */
@Component({
  selector: 'app-tableau-de-bord',
  imports: [RouterLink, Icone, ApercuNotifications, ApercuCommunaute],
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

    <!-- Widgets des services : un composant par equipe -->
    <app-apercu-notifications />
    <app-apercu-communaute />
  `,
  styles: [`
    .acces { display: grid; grid-template-columns: repeat(auto-fit, minmax(128px, 1fr)); gap: 10px; margin-bottom: 36px; }
    .acces-service { display: flex; flex-direction: column; gap: 6px; padding: 14px; background: var(--surface); border: 1px solid var(--bord);
                     border-top: 3px solid var(--service); border-radius: var(--rayon); color: var(--encre); font-weight: 700; }
    .acces-service small { font-weight: 400; margin-top: auto; }
    .acces-service:hover { text-decoration: none; border-color: var(--bord-fort); background: var(--service-clair); }
    .acces-icone { color: var(--service); display: inline-flex; }
    .acces-nom { line-height: 1.25; }
  `]
})
export class TableauDeBordPage {
  private session = inject(Session);
  services = SERVICES;
  prenom = computed(() => this.session.nom().split(' ')[0]);
}
