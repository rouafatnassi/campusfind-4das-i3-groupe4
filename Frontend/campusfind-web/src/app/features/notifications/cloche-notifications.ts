import { Component, DestroyRef, ElementRef, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Icone } from '../../components/icone';
import { Ui } from '../../core/ui';
import { NotificationsApi } from './notifications.api';
import { Notification, lienNotification } from './notifications.models';
import { NotificationItem } from './notification-item';

/**
 * Cloche de la barre du haut (layout/app-shell.ts).
 * Toutes les 15 s, elle demande au Notification Service le nombre de notifications non lues :
 * on voit arriver en direct les evenements publies dans RabbitMQ par les autres services.
 */
@Component({
  selector: 'app-cloche-notifications',
  imports: [Icone, RouterLink, NotificationItem],
  styleUrl: './notifications.scss',
  host: { class: 'cloche ms7', '(document:click)': 'clicDehors($event)' },
  template: `
    <button class="icone cloche-bouton" [class.hors-ligne]="!api.disponible()" (click)="basculer()"
            [attr.aria-label]="'Notifications, ' + api.nonLues() + ' non lue(s)'" aria-haspopup="true" [attr.aria-expanded]="ouvert()"
            [title]="api.disponible() ? 'Notifications' : 'Notification Service indisponible'">
      <app-icone nom="cloche" />
      @if (api.nonLues() > 0) { <span class="cloche-compteur">{{ api.nonLues() > 99 ? '99+' : api.nonLues() }}</span> }
    </button>

    @if (ouvert()) {
      <div class="cloche-panneau" role="dialog" aria-label="Dernières notifications">
        <div class="cloche-entete">
          <b>Notifications</b>
          @if (api.nonLues() > 0) { <button class="lien" (click)="toutLire()">Tout marquer comme lu</button> }
        </div>
        <div class="cloche-liste">
          @if (!api.disponible()) {
            <p class="vide-petit">Le Notification Service ne répond pas.</p>
          } @else {
            @for (n of liste(); track n.id) {
              <app-notification-item [notif]="n" [compacte]="true" (ouvrir)="ouvrir($event)" />
            } @empty { <p class="vide-petit">Aucune notification pour le moment.</p> }
          }
        </div>
        <a class="cloche-pied" routerLink="/app/notifications" (click)="ouvert.set(false)">Voir toutes les notifications</a>
      </div>
    }
  `
})
export class ClocheNotifications {
  api = inject(NotificationsApi);
  private ui = inject(Ui);
  private router = inject(Router);
  private hote = inject(ElementRef<HTMLElement>);
  ouvert = signal(false);
  liste = signal<Notification[]>([]);
  private precedent: number | null = null;

  constructor() {
    this.rafraichir();
    const minuterie = setInterval(() => {
      if (this.api.disponible()) this.rafraichir();
    }, 15000);
    inject(DestroyRef).onDestroy(() => clearInterval(minuterie));
  }

  private rafraichir() {
    const etaitIndisponible = !this.api.disponible();
    this.api.rafraichirCompteur().subscribe({
      next: ({ count }) => {
        // Une notification vient d'arriver (evenement RabbitMQ traite par MS7)
        if (this.precedent !== null && count > this.precedent) {
          const n = count - this.precedent;
          this.ui.toast(n === 1 ? 'Nouvelle notification' : `${n} nouvelles notifications`);
          if (this.ouvert()) this.chargerListe();
        }
        this.precedent = count;
        if (etaitIndisponible && this.ouvert()) this.chargerListe();
      },
      error: () => {}
    });
  }

  private chargerListe() {
    this.api.dernieres().subscribe({ next: l => this.liste.set(l.slice(0, 6)), error: () => this.liste.set([]) });
  }

  basculer() {
    this.ouvert.update(o => !o);
    if (this.ouvert()) {
      if (this.api.disponible()) this.chargerListe();
      else this.rafraichir();
    }
  }

  ouvrir(n: Notification) {
    this.ouvert.set(false);
    if (n.statut === 'NON_LUE') this.api.marquerLue(n.id).subscribe({ error: () => {} });
    const lien = lienNotification(n);
    if (lien) this.router.navigate(lien);
  }

  toutLire() {
    this.api.toutLire().subscribe({ next: () => { this.precedent = 0; this.chargerListe(); }, error: () => {} });
  }

  clicDehors(e: Event) {
    if (this.ouvert() && !this.hote.nativeElement.contains(e.target as Node)) this.ouvert.set(false);
  }
}
