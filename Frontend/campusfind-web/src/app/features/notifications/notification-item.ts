import { Component, computed, input, output } from '@angular/core';
import { serviceParBackend } from '../../core/services';
import { depuis } from '../../core/format';
import { LIBELLES_TYPE, Notification, lienNotification } from './notifications.models';

/** Une notification (liste de la page, panneau de la cloche, widget du tableau de bord). */
@Component({
  selector: 'app-notification-item',
  styleUrl: './notifications.scss',
  host: { '[class]': 'classeService()', style: 'display: block' },
  template: `
    @let n = notif();
    <div class="notif" [class.non-lue]="n.statut === 'NON_LUE'" [class.compacte]="compacte()" [class.cliquable]="!!lien()"
         (click)="lien() && ouvrir.emit(n)" [attr.role]="lien() ? 'link' : null">
      <span class="point" aria-hidden="true"></span>
      <div class="notif-corps">
        <div class="notif-titre">
          <b>{{ n.titre }}</b>
          @if (n.priorite === 'IMPORTANTE') { <span class="badge rouge">Important</span> }
        </div>
        @if (n.contenu) { <p>{{ n.contenu }}</p> }
        <div class="notif-meta">
          <span>{{ depuis(n.creeLe) }}</span>
          <span>{{ service()?.nom ?? n.serviceSource }}</span>
          @if (!compacte()) { <span>{{ libelleType() }}</span> }
        </div>
      </div>
      @if (!compacte()) {
        <div class="notif-actions" (click)="$event.stopPropagation()">
          @if (n.statut === 'NON_LUE') { <button class="sec petit" (click)="lire.emit(n)">Marquer comme lue</button> }
          @if (n.statut !== 'ARCHIVEE') { <button class="sec petit" (click)="archiver.emit(n)">Archiver</button> }
        </div>
      }
    </div>
  `
})
export class NotificationItem {
  notif = input.required<Notification>();
  compacte = input(false);
  ouvrir = output<Notification>();
  lire = output<Notification>();
  archiver = output<Notification>();

  service = computed(() => serviceParBackend(this.notif().serviceSource));
  classeService = computed(() => this.service()?.code ?? 'ms7');
  libelleType = computed(() => LIBELLES_TYPE[this.notif().type] ?? this.notif().type);
  lien = computed(() => lienNotification(this.notif()));
  depuis = depuis;
}
