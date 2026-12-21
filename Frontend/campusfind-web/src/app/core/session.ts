import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { retenirNom } from './annuaire';

/**
 * Etudiant connecte : UNE seule identite pour tous les microservices.
 *
 * id = identifiant NUMERIQUE de User Management (MS1), celui qu'attendent
 * Study Community, Room Reservation, Lost & Found et Notifications.
 * Il est envoye dans l'entete X-Student-Id par core/identite.interceptor.ts.
 * Le nom vient de MS1 (verifie a la connexion, voir pages/connexion.page.ts).
 *
 * Avec Keycloak (S8), seul ce fichier et l'intercepteur changeront :
 * l'id viendra du jeton au lieu du formulaire de connexion.
 */
export interface Utilisateur { id: string; nom: string; }

// Cle deja utilisee par les modules Room Reservation et Lost & Found
const CLE_ID = 'campusfind-user-id';
const CLE_NOM = 'campusfind-user-nom';
const CLE_RECENTS = 'campusfind-comptes-recents';
const MAX_RECENTS = 4;

@Injectable({ providedIn: 'root' })
export class Session {
  readonly utilisateur = signal<Utilisateur | null>(lire());
  /** Id de l'etudiant connecte ('' si personne). */
  readonly id = computed(() => this.utilisateur()?.id ?? '');
  readonly nom = computed(() => this.utilisateur()?.nom ?? '');
  /** Derniers comptes utilises sur ce navigateur (raccourcis de la page de connexion). */
  readonly recents = signal<Utilisateur[]>(lireRecents());

  constructor() {
    const u = this.utilisateur();
    if (u) retenirNom(u.id, u.nom);
  }

  /** Ouvre la session d'un etudiant deja verifie aupres de User Management. */
  connecter(u: Utilisateur) {
    try { localStorage.setItem(CLE_ID, u.id); localStorage.setItem(CLE_NOM, u.nom); } catch { /* navigation privee */ }
    retenirNom(u.id, u.nom);
    this.utilisateur.set(u);
    const recents = [u, ...this.recents().filter(r => r.id !== u.id)].slice(0, MAX_RECENTS);
    this.recents.set(recents);
    try { localStorage.setItem(CLE_RECENTS, JSON.stringify(recents)); } catch { /* navigation privee */ }
  }

  deconnecter() {
    try { localStorage.removeItem(CLE_ID); localStorage.removeItem(CLE_NOM); } catch { /* navigation privee */ }
    this.utilisateur.set(null);
  }
}

function lire(): Utilisateur | null {
  try {
    const id = localStorage.getItem(CLE_ID);
    if (!id || !/^\d+$/.test(id)) return null;
    return { id, nom: localStorage.getItem(CLE_NOM) || `Étudiant n°${id}` };
  } catch { return null; }
}

function lireRecents(): Utilisateur[] {
  try {
    const liste = JSON.parse(localStorage.getItem(CLE_RECENTS) || '[]');
    return Array.isArray(liste)
      ? liste.filter(u => u && /^\d+$/.test(String(u.id)) && typeof u.nom === 'string').slice(0, MAX_RECENTS)
      : [];
  } catch { return []; }
}

/** Garde : l'espace /app est reserve aux etudiants connectes. */
export const connecteGuard: CanActivateFn = () =>
  inject(Session).id() ? true : inject(Router).createUrlTree(['/connexion']);
