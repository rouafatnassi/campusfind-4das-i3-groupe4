import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Api } from './api';

/** Garde : l'espace /app est reserve aux etudiants connectes. */
export const connecteGuard: CanActivateFn = () => {
  const api = inject(Api);
  return api.etudiant() ? true : inject(Router).createUrlTree(['/connexion']);
};
