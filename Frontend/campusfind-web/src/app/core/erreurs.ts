import { inject } from '@angular/core';
import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { Ui } from './ui';

/**
 * A mettre sur une requete qui gere ses erreurs elle-meme (ex. rafraichissement automatique) :
 * this.http.get(url, { context: new HttpContext().set(SANS_TOAST, true) })
 */
export const SANS_TOAST = new HttpContextToken<boolean>(() => false);

/**
 * Intercepteur HTTP commun : affiche l'erreur renvoyee par le backend dans une notification.
 * Messages lus dans "message" (Study Community, Notifications) ou "detail" (ProblemDetail Spring).
 */
export const erreursInterceptor: HttpInterceptorFn = (req, next) => {
  const ui = inject(Ui);
  const router = inject(Router);
  return next(req).pipe(tap({
    error: (e: HttpErrorResponse) => {
      if (req.context.get(SANS_TOAST)) return;
      if (e.status === 401) { router.navigate(['/connexion']); return; }
      const backend: string | undefined = typeof e.error === 'object' ? (e.error?.message || e.error?.detail) : undefined;
      const message = e.status === 0
        ? 'Le serveur ne répond pas. Vérifiez que la Gateway (port 8090) est démarrée.'
        : e.status >= 500 && !backend
          ? 'Le service est momentanément indisponible. Réessayez dans quelques instants.'
          : backend || 'Une erreur est survenue.';
      ui.toast(message, 'ko');
    }
  }));
};
