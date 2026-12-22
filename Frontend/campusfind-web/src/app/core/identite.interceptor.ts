import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { Session } from './session';

/**
 * Ajoute l'identite de l'etudiant a TOUS les appels /api (tous les microservices).
 * Avant Keycloak : entete X-Student-Id (mode demo des services).
 * Avec Keycloak : remplacer par "Authorization: Bearer <jeton>".
 */
export const identiteInterceptor: HttpInterceptorFn = (req, next) => {
  const id = inject(Session).id();
  if (!id || !req.url.startsWith('/api/') || req.headers.has('X-Student-Id')) return next(req);
  return next(req.clone({ setHeaders: { 'X-Student-Id': id } }));
};
