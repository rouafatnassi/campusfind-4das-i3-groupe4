import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { SANS_TOAST } from '../../core/erreurs';
import { Notification, PreferenceNotification, StatutNotification } from './notifications.models';

/**
 * Appels REST du Notification Service (MS7) via la Gateway : /api/notifications/** -> lb://notification-service.
 * Contrats du document de conception MS7 (section 3).
 */
@Injectable({ providedIn: 'root' })
export class NotificationsApi {
  private http = inject(HttpClient);
  private base = '/api/notifications';

  /** Nombre de notifications non lues (badge de la cloche), partage par tous les composants. */
  readonly nonLues = signal(0);
  /** false si le Notification Service ne repond pas (la cloche s'affiche grisee). */
  readonly disponible = signal(true);

  mesNotifications(statut?: StatutNotification): Observable<Notification[]> {
    return this.http.get<Notification[]>(`${this.base}/me`, statut ? { params: { statut } } : {});
  }

  /** Rafraichissement silencieux (sans message d'erreur) : utilise par la cloche toutes les 15 s. */
  rafraichirCompteur(): Observable<{ count: number }> {
    return this.http.get<{ count: number }>(`${this.base}/me/unread-count`,
      { context: new HttpContext().set(SANS_TOAST, true) }).pipe(tap({
        next: r => { this.nonLues.set(r.count); this.disponible.set(true); },
        error: () => this.disponible.set(false)
      }));
  }

  dernieres(): Observable<Notification[]> {
    return this.http.get<Notification[]>(`${this.base}/me`, { context: new HttpContext().set(SANS_TOAST, true) });
  }

  marquerLue(id: string) {
    return this.http.patch<Notification>(`${this.base}/${id}/read`, {}).pipe(tap(() => this.compteurApresAction()));
  }
  toutLire() {
    return this.http.patch<{ modifiees: number }>(`${this.base}/me/read-all`, {}).pipe(tap(() => this.nonLues.set(0)));
  }
  archiver(id: string) {
    return this.http.patch<Notification>(`${this.base}/${id}/archive`, {}).pipe(tap(() => this.compteurApresAction()));
  }

  preferences() { return this.http.get<PreferenceNotification>(`${this.base}/preferences/me`); }
  enregistrerPreferences(p: Pick<PreferenceNotification, 'canauxActifs' | 'typesDesactives'>) {
    return this.http.put<PreferenceNotification>(`${this.base}/preferences/me`, p);
  }

  private compteurApresAction() { this.rafraichirCompteur().subscribe({ error: () => {} }); }
}
