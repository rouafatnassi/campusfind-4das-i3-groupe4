import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { serviceParCode } from '../core/services';
import { Icone } from '../components/icone';

/**
 * Page d'attente d'un microservice pas encore integre au frontend.
 * Chaque equipe remplace la route 'services/:code' de son service par ses propres pages.
 */
@Component({
  selector: 'app-service-a-venir',
  imports: [RouterLink, Icone],
  template: `
    @if (service(); as s) {
      <section class="carte service attente">
        <span class="grande-icone"><app-icone [nom]="s.icone" [taille]="30" /></span>
        <h1>{{ s.nom }}</h1>
        <p>{{ s.description }}</p>
        <p class="muet">Ce service sera bientôt disponible dans CampusFind.</p>
        <a class="bouton sec" routerLink="/app">Retour à l'accueil</a>
      </section>
    } @else {
      <section class="carte vide">Ce service n'existe pas. <a routerLink="/app">Retour à l'accueil</a></section>
    }
  `,
  styles: [`
    .attente { max-width: 620px; margin: 40px auto; text-align: center; padding: 48px 40px; }
    .attente p { max-width: 46ch; margin-left: auto; margin-right: auto; }
    .grande-icone { width: 64px; height: 64px; border-radius: 16px; display: inline-grid; place-items: center; color: var(--service); background: var(--service-clair); margin-bottom: 14px; }
    .bouton { margin-top: 10px; }
  `]
})
export class ServiceAVenirPage {
  code = input.required<string>();
  service = computed(() => serviceParCode(this.code()));
}
