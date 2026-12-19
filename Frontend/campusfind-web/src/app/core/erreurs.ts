import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { Ui } from './ui';

/**
 * Intercepteur HTTP commun : affiche l'erreur renvoyee par le backend dans une notification.
 * Le backend renvoie toujours { status, message } (voir ApiErrors.java).
 */
export const erreursInterceptor: HttpInterceptorFn = (req, next) => {
  const ui = inject(Ui);
  const router = inject(Router);
  return next(req).pipe(tap({
    error: (e: HttpErrorResponse) => {
      if (e.status === 401) { router.navigate(['/connexion']); return; }
      const message = e.status === 0
        ? 'Le serveur ne répond pas. Vérifiez votre connexion puis réessayez.'
        : e.status >= 500 && !e.error?.message
          ? 'Le service est momentanément indisponible. Réessayez dans quelques instants.'
          : e.error?.message || 'Une erreur est survenue.';
      ui.toast(message, 'ko');
    }
  }));
};
