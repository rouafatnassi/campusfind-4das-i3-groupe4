import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { NotificationsApi } from './notifications.api';
import { Notification, lienNotification } from './notifications.models';
import { NotificationItem } from './notification-item';

/** Widget du tableau de bord : les 3 dernieres notifications non lues. */
@Component({
  selector: 'app-apercu-notifications',
  imports: [RouterLink, NotificationItem],
  styleUrl: './notifications.scss',
  host: { class: 'ms7' },
  template: `
    @if (nonLues().length) {
      <section class="bloc">
        <div class="entete-section">
          <h2 class="titre-module"><span class="point-service"></span> Nouvelles notifications</h2>
          <a routerLink="/app/notifications">Tout voir</a>
        </div>
        <div class="carte">
          @for (n of nonLues(); track n.id) {
            <app-notification-item [notif]="n" [compacte]="true" (ouvrir)="ouvrir($event)" />
          }
        </div>
      </section>
    }
  `,
  styles: [`.bloc { margin-bottom: 32px; } .bloc .carte { padding: 8px; }`]
})
export class ApercuNotifications {
  private api = inject(NotificationsApi);
  private router = inject(Router);
  nonLues = signal<Notification[]>([]);

  constructor() {
    // Silencieux : si MS7 est arrete, le widget ne s'affiche simplement pas
    this.api.dernieres().subscribe({
      next: l => this.nonLues.set(l.filter(n => n.statut === 'NON_LUE').slice(0, 3)),
      error: () => {}
    });
  }

  ouvrir(n: Notification) {
    this.api.marquerLue(n.id).subscribe({ error: () => {} });
    const lien = lienNotification(n);
    if (lien) this.router.navigate(lien);
  }
}
