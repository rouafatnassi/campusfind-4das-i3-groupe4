import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';
import { keycloak, seConnecter } from './auth';
import { Session } from './session';

/**
 * Ajoute le jeton Keycloak a tous les appels /api.
 * X-Student-Id reste envoye pour les microservices qui ne lisent pas encore le jeton.
 */
export const identiteInterceptor: HttpInterceptorFn = (req, next) => {
  const session = inject(Session);
  if (!keycloak.authenticated || !req.url.startsWith('/api/')) return next(req);
  const jeton = keycloak.updateToken(30).catch(async e => { await seConnecter(); throw e; });
  return from(jeton).pipe(switchMap(() => {
    let headers = req.headers.set('Authorization', `Bearer ${keycloak.token}`);
    if (session.id()) headers = headers.set('X-Student-Id', session.id());
    return next(req.clone({ headers }));
  }));
};
