import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient, HttpContext, HttpErrorResponse } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { keycloak } from './auth';
import { retenirNom } from './annuaire';
import { SANS_TOAST } from './erreurs';

/**
 * Utilisateur connecte : l'identite vient du jeton Keycloak, l'id NUMERIQUE et le nom
 * viennent de User Management (GET /api/users/me, qui cree le profil a la 1re connexion).
 */
export interface Profil {
  id: number; firstName: string; lastName: string; pseudo: string; email: string;
  profilePicture: string | null; bio: string | null;
}

@Injectable({ providedIn: 'root' })
export class Session {
  private http = inject(HttpClient);
  readonly profil = signal<Profil | null>(null);
  readonly erreur = signal('');
  readonly id = computed(() => String(this.profil()?.id ?? ''));
  readonly nom = computed(() => {
    const p = this.profil();
    return p ? `${p.firstName} ${p.lastName}` : '';
  });

  estAdmin(): boolean { return keycloak.hasRealmRole('ADMIN'); }

  async charger(): Promise<void> {
    if (!keycloak.authenticated) return;
    try {
      this.definir(await firstValueFrom(this.http.get<Profil>('/api/users/me',
        { context: new HttpContext().set(SANS_TOAST, true) })));
    } catch (e) {
      const http = e as HttpErrorResponse;
      this.erreur.set(http.status === 403
        ? 'Accès refusé : compte désactivé ou sans rôle STUDENT/ADMIN.'
        : 'Impossible de charger votre profil. Vérifiez la Gateway et User Management.');
    }
  }

  definir(p: Profil) {
    this.profil.set(p);
    this.erreur.set('');
    retenirNom(String(p.id), `${p.firstName} ${p.lastName}`);
  }
}

/** Espace etudiant : connexion obligatoire, les administrateurs sont renvoyes vers /admin. */
export const connecteGuard: CanActivateFn = () => {
  const session = inject(Session);
  const router = inject(Router);
  if (!session.id()) return router.createUrlTree(['/connexion']);
  return session.estAdmin() ? router.createUrlTree(['/admin']) : true;
};

export const adminGuard: CanActivateFn = () => {
  const session = inject(Session);
  const router = inject(Router);
  if (!session.id()) return router.createUrlTree(['/connexion']);
  return session.estAdmin() ? true : router.createUrlTree(['/app']);
};
