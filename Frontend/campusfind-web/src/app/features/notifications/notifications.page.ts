import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Ui } from '../../core/ui';
import { NotificationsApi } from './notifications.api';
import {
  LIBELLES_TYPE, Notification, StatutNotification, TypeNotification, lienNotification
} from './notifications.models';
import { NotificationItem } from './notification-item';

type Filtre = 'NON_LUE' | 'TOUTES' | 'ARCHIVEE';

/** Mes notifications (GET /api/notifications/me) et mes preferences (PUT /api/notifications/preferences/me). */
@Component({
  selector: 'app-notifications',
  imports: [FormsModule, NotificationItem],
  styleUrl: './notifications.scss',
  template: `
    <div class="entete">
      <div>
        <h1>Notifications</h1>
        <p class="muet">Les nouvelles de tous les services, reçues par RabbitMQ et enregistrées par le Notification Service.</p>
      </div>
      @if (api.nonLues() > 0) { <button class="sec" (click)="toutLire()">Tout marquer comme lu</button> }
    </div>

    <div class="barre-filtres">
      <div class="segments">
        <button [class.on]="filtre() === 'NON_LUE'" (click)="choisir('NON_LUE')">Non lues <span class="compteur">{{ api.nonLues() }}</span></button>
        <button [class.on]="filtre() === 'TOUTES'" (click)="choisir('TOUTES')">Toutes</button>
        <button [class.on]="filtre() === 'ARCHIVEE'" (click)="choisir('ARCHIVEE')">Archivées</button>
      </div>
      <span class="espace"></span>
      <button class="sec" (click)="prefsOuvertes.set(!prefsOuvertes())">Préférences</button>
    </div>

    @if (prefsOuvertes()) {
      <section class="carte">
        <h2>Ce que je veux recevoir</h2>
        <p class="muet">Une catégorie décochée n'est plus enregistrée pour vous (règle « autorise(type, canal) » de la conception).</p>
        <div class="preferences">
          @for (t of types; track t) {
            <label class="case"><input type="checkbox" [checked]="!desactives().includes(t)" (change)="basculerType(t)"> {{ libelles[t] }}</label>
          }
        </div>
        <div class="boutons"><button (click)="enregistrerPreferences()">Enregistrer mes préférences</button></div>
      </section>
    }

    @if (erreur()) {
      <div class="carte indisponible">
        <b>Le Notification Service ne répond pas.</b>
        <p class="muet">Vérifiez qu'il est démarré (Backend/notification-messaging-service, port 8087) et enregistré dans Eureka.</p>
      </div>
    } @else {
      <div class="carte">
        @for (n of liste(); track n.id) {
          <app-notification-item [notif]="n" (ouvrir)="ouvrir($event)" (lire)="lire($event)" (archiver)="archiver($event)" />
        } @empty {
          <p class="vide">{{ filtre() === 'NON_LUE' ? 'Vous avez tout lu.' : 'Aucune notification.' }}</p>
        }
      </div>
    }
  `
})
export class NotificationsPage {
  api = inject(NotificationsApi);
  private ui = inject(Ui);
  private router = inject(Router);

  filtre = signal<Filtre>('NON_LUE');
  notifications = signal<Notification[]>([]);
  erreur = signal(false);
  prefsOuvertes = signal(false);
  desactives = signal<TypeNotification[]>([]);
  types = Object.keys(LIBELLES_TYPE) as TypeNotification[];
  libelles = LIBELLES_TYPE;

  liste = computed(() => this.filtre() === 'NON_LUE'
    ? this.notifications().filter(n => n.statut === 'NON_LUE')
    : this.notifications());

  constructor() {
    this.charger();
    this.api.preferences().subscribe({ next: p => this.desactives.set(p.typesDesactives), error: () => {} });
  }

  choisir(f: Filtre) { this.filtre.set(f); this.charger(); }

  charger() {
    const statut: StatutNotification | undefined = this.filtre() === 'ARCHIVEE' ? 'ARCHIVEE' : undefined;
    this.api.mesNotifications(statut).subscribe({
      next: l => { this.notifications.set(l); this.erreur.set(false); },
      error: () => this.erreur.set(true)
    });
    this.api.rafraichirCompteur().subscribe({ error: () => {} });
  }

  ouvrir(n: Notification) {
    if (n.statut === 'NON_LUE') this.api.marquerLue(n.id).subscribe({ error: () => {} });
    const lien = lienNotification(n);
    if (lien) this.router.navigate(lien);
  }
  lire(n: Notification) { this.api.marquerLue(n.id).subscribe({ next: () => this.charger(), error: () => {} }); }
  archiver(n: Notification) {
    this.api.archiver(n.id).subscribe({ next: () => { this.ui.toast('Notification archivée'); this.charger(); }, error: () => {} });
  }
  toutLire() {
    this.api.toutLire().subscribe({ next: r => { this.ui.toast(`${r.modifiees} notification(s) marquée(s) comme lue(s)`); this.charger(); }, error: () => {} });
  }

  basculerType(t: TypeNotification) {
    this.desactives.update(l => l.includes(t) ? l.filter(x => x !== t) : [...l, t]);
  }
  enregistrerPreferences() {
    this.api.enregistrerPreferences({ canauxActifs: ['IN_APP'], typesDesactives: this.desactives() }).subscribe({
      next: () => { this.ui.toast('Préférences enregistrées'); this.prefsOuvertes.set(false); },
      error: () => {}
    });
  }
}
