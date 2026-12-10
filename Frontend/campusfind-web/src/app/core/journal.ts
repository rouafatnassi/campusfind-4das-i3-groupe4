import { Injectable, inject, signal } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { tap } from 'rxjs';
import { Ui } from './ui';

export interface Ligne { heure: string; methode: string; url: string; status: number; message: string; ok: boolean; }

/** Console API : garde la trace de chaque requete (methode, URL, code HTTP) pour les tests du CRUD. */
@Injectable({ providedIn: 'root' })
export class Journal {
  readonly lignes = signal<Ligne[]>([]);
  ajouter(l: Ligne) { this.lignes.update(ls => [l, ...ls].slice(0, 80)); }
  vider() { this.lignes.set([]); }
}

/** Intercepteur HTTP : alimente la console API et affiche les erreurs du backend en notification. */
export const journalInterceptor: HttpInterceptorFn = (req, next) => {
  const journal = inject(Journal);
  const ui = inject(Ui);
  const heure = new Date().toLocaleTimeString('fr-FR');
  const url = req.urlWithParams;
  return next(req).pipe(tap({
    next: ev => {
      if (ev instanceof HttpResponse) {
        journal.ajouter({ heure, methode: req.method, url, status: ev.status, ok: true, message: 'OK' });
      }
    },
    error: (e: HttpErrorResponse) => {
      const message = e.error?.message || (e.status === 0 ? 'Serveur injoignable : la Gateway (8090) est-elle démarrée ?' : e.statusText);
      journal.ajouter({ heure, methode: req.method, url, status: e.status, ok: false, message });
      if (!url.startsWith('/rabbitmq-api')) ui.toast(`${e.status || 'Erreur'} · ${message}`, 'ko');
    }
  }));
};
