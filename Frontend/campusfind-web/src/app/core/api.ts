import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

// ---------- Types (memes noms que les entites Java / le diagramme de classes) ----------
export type Visibilite = 'PUBLIC' | 'PRIVE';
export type Role = 'PROPRIETAIRE' | 'MODERATEUR' | 'MEMBRE';
export type Mode = 'PRESENTIEL' | 'EN_LIGNE' | 'HYBRIDE';

export interface Matiere { id: number; code: string; nom: string; niveau: string; active: boolean; creeLe: string; }
export interface Groupe {
  id: number; matiereId: number; createurId: string; nom: string; description: string | null;
  capaciteMax: number; visibilite: Visibilite; statut: 'ACTIF' | 'ARCHIVE'; creeLe: string; modifieLe: string | null;
}
export interface GroupeVue { groupe: Groupe; membresActifs: number; monStatut: string | null; monRole: Role | null; }
export interface Adhesion {
  id: number; groupeId: number; etudiantId: string; role: Role; statut: string;
  demandeLe: string; valideeLe: string | null; sortieLe: string | null;
}
export interface Message {
  id: number; groupeId: number; auteurId: string; contenu: string;
  envoyeLe: string; modifieLe: string | null; supprimeLe: string | null;
}
export interface Seance {
  id: number; groupeId: number; organisateurId: string; titre: string; description: string | null;
  debut: string; fin: string; mode: Mode; espaceId: number | null; reservationId: number | null;
  lienVisio: string | null; capaciteMax: number; statut: string; creeLe: string;
}
export interface SeanceVue { seance: Seance; inscrits: number; maParticipation: string | null; }
export interface Participation {
  id: number; seanceId: number; etudiantId: string; statut: string; inscritLe: string; annuleLe: string | null;
}
export interface Etudiant { id: string; nom: string; }
export interface MembreProfil { adhesion: Adhesion; profil: Etudiant; }
export interface Verification {
  etudiantId: string; nomEtudiant: string; salleId: number; salleDisponible: boolean; message: string;
}

/** Tous les appels passent par l'API Gateway (proxy Angular /api -> http://localhost:8090). */
@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);
  private base = '/api/community';

  /** Etudiant connecte (envoye dans l'entete X-Student-Id, en attendant Keycloak). */
  readonly etudiant = signal(lireSession());

  connecter(id: string) {
    const propre = id.trim().toLowerCase();
    try { localStorage.setItem('etudiant', propre); } catch { /* navigation privee */ }
    this.etudiant.set(propre);
  }

  deconnecter() {
    try { localStorage.removeItem('etudiant'); } catch { /* navigation privee */ }
    this.etudiant.set('');
  }

  /** Conserve pour compatibilite : changer d'etudiant = se reconnecter. */
  changerEtudiant(id: string) { this.connecter(id); }

  private h() { return { headers: new HttpHeaders({ 'X-Student-Id': this.etudiant() }) }; }

  // ----- Matieres -----
  matieres(): Observable<Matiere[]> { return this.http.get<Matiere[]>(`${this.base}/subjects?all=true`); }
  creerMatiere(m: Partial<Matiere>) { return this.http.post<Matiere>(`${this.base}/subjects`, m, this.h()); }
  modifierMatiere(id: number, m: Partial<Matiere>) { return this.http.put<Matiere>(`${this.base}/subjects/${id}`, m, this.h()); }
  desactiverMatiere(id: number) { return this.http.post<Matiere>(`${this.base}/subjects/${id}/deactivate`, {}, this.h()); }
  activerMatiere(id: number) { return this.http.post<Matiere>(`${this.base}/subjects/${id}/activate`, {}, this.h()); }
  supprimerMatiere(id: number) { return this.http.delete<void>(`${this.base}/subjects/${id}`, this.h()); }

  // ----- Groupes -----
  groupes(search = '', archives = false): Observable<GroupeVue[]> {
    const params: Record<string, string> = { archives: String(archives) };
    if (search) params['search'] = search;
    return this.http.get<GroupeVue[]>(`${this.base}/groups`, { ...this.h(), params });
  }
  groupe(id: number) { return this.http.get<GroupeVue>(`${this.base}/groups/${id}`, this.h()); }
  creerGroupe(g: object) { return this.http.post<GroupeVue>(`${this.base}/groups`, g, this.h()); }
  modifierGroupe(id: number, g: object) { return this.http.put<GroupeVue>(`${this.base}/groups/${id}`, g, this.h()); }
  archiverGroupe(id: number) { return this.http.post<GroupeVue>(`${this.base}/groups/${id}/archive`, {}, this.h()); }
  supprimerGroupe(id: number) { return this.http.delete<void>(`${this.base}/groups/${id}`, this.h()); }

  // ----- Adhesions -----
  rejoindre(id: number) { return this.http.post<Adhesion>(`${this.base}/groups/${id}/join`, {}, this.h()); }
  quitter(id: number) { return this.http.post<Adhesion>(`${this.base}/groups/${id}/leave`, {}, this.h()); }
  membres(id: number) { return this.http.get<Adhesion[]>(`${this.base}/groups/${id}/members`, this.h()); }
  profil(g: number, m: number) { return this.http.get<MembreProfil>(`${this.base}/groups/${g}/members/${m}/profile`, this.h()); }
  decider(g: number, m: number, accepter: boolean) {
    return this.http.post<Adhesion>(`${this.base}/groups/${g}/members/${m}/decision`, { accepter }, this.h());
  }
  changerRole(g: number, m: number, role: Role) {
    return this.http.put<Adhesion>(`${this.base}/groups/${g}/members/${m}/role`, { role }, this.h());
  }
  transferer(g: number, m: number) { return this.http.post<Adhesion>(`${this.base}/groups/${g}/members/${m}/transfer`, {}, this.h()); }
  exclure(g: number, m: number) { return this.http.post<Adhesion>(`${this.base}/groups/${g}/members/${m}/remove`, {}, this.h()); }

  // ----- Messages -----
  messages(g: number) { return this.http.get<Message[]>(`${this.base}/groups/${g}/messages`, this.h()); }
  envoyer(g: number, contenu: string) { return this.http.post<Message>(`${this.base}/groups/${g}/messages`, { contenu }, this.h()); }
  modifierMessage(id: number, contenu: string) { return this.http.put<Message>(`${this.base}/messages/${id}`, { contenu }, this.h()); }
  supprimerMessage(id: number) { return this.http.delete<void>(`${this.base}/messages/${id}`, this.h()); }

  // ----- Seances -----
  mesSeances() { return this.http.get<SeanceVue[]>(`${this.base}/sessions/mine`, this.h()); }
  seances(g: number) { return this.http.get<SeanceVue[]>(`${this.base}/sessions`, { ...this.h(), params: { groupId: g } }); }
  creerSeance(s: object) { return this.http.post<SeanceVue>(`${this.base}/sessions`, s, this.h()); }
  modifierSeance(id: number, s: object) { return this.http.put<SeanceVue>(`${this.base}/sessions/${id}`, s, this.h()); }
  annulerSeance(id: number) { return this.http.post<SeanceVue>(`${this.base}/sessions/${id}/cancel`, {}, this.h()); }
  terminerSeance(id: number) { return this.http.post<SeanceVue>(`${this.base}/sessions/${id}/complete`, {}, this.h()); }
  supprimerSeance(id: number) { return this.http.delete<void>(`${this.base}/sessions/${id}`, this.h()); }

  // ----- Participations -----
  inscrire(id: number) { return this.http.post<Participation>(`${this.base}/sessions/${id}/join`, {}, this.h()); }
  desinscrire(id: number) { return this.http.post<Participation>(`${this.base}/sessions/${id}/leave`, {}, this.h()); }
  participants(id: number) { return this.http.get<Participation[]>(`${this.base}/sessions/${id}/participants`, this.h()); }
  presence(s: number, p: number, statut: 'PRESENT' | 'ABSENT') {
    return this.http.put<Participation>(`${this.base}/sessions/${s}/participants/${p}/presence`, { statut }, this.h());
  }

  // ----- S6 : OpenFeign -----
  verifier(etudiantId: string, salleId: number, debut: string, fin: string) {
    return this.http.get<Verification>(`${this.base}/s6/verifier`, { params: { etudiantId, salleId, debut, fin } });
  }
}

function lireSession(): string {
  try { return localStorage.getItem('etudiant') || ''; } catch { return ''; }
}

/** "2026-12-12T14:00" (input datetime-local) -> "2026-12-12T14:00:00" (LocalDateTime Java). */
export function versJava(v: string): string { return v && v.length === 16 ? v + ':00' : v; }

/** Date lisible : "12/12 14:00". */
export function court(v: string | null): string {
  if (!v) return '';
  const d = new Date(v);
  return d.toLocaleString('fr-FR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' });
}

/** Valeur par defaut d'un champ datetime-local : dans N jours a H heures. */
export function dansJours(n: number, heure: number): string {
  const d = new Date();
  d.setDate(d.getDate() + n);
  d.setHours(heure, 0, 0, 0);
  const p = (x: number) => String(x).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:00`;
}
