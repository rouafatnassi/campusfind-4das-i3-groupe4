import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export type Visibility = 'PUBLIC' | 'PRIVE';
export type Role = 'PROPRIETAIRE' | 'MODERATEUR' | 'MEMBRE';
export type Mode = 'PRESENTIEL' | 'EN_LIGNE' | 'HYBRIDE';
export type SessionStatus = 'PENDING_ROOM' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED' | 'COMPLETED';

export interface Subject { id: number; code: string; nom: string; niveau: string; active: boolean; }
export interface Group {
  id: number; matiereId: number; createurId: string; nom: string; description: string;
  capaciteMax: number; visibilite: Visibility; statut: 'ACTIF' | 'ARCHIVE'; creeLe: string;
}
export interface GroupView { groupe: Group; membresActifs: number; monStatut: string | null; monRole: Role | null; }
export interface Membership { id: number; groupeId: number; etudiantId: string; role: Role; statut: string; demandeLe: string; }
export interface GroupMessage { id: number; groupeId: number; auteurId: string; contenu: string; envoyeLe: string; modifieLe?: string; }
export interface Session {
  id: number; groupeId: number; organisateurId: string; titre: string; description: string;
  debut: string; fin: string; mode: Mode; espaceId: number | null; reservationId: number | null;
  lienVisio: string | null; capaciteMax: number; statut: SessionStatus; creeLe: string;
}
export interface SessionView { seance: Session; inscrits: number; maParticipation: string | null; }
export interface SessionCreate { groupeId: number; titre: string; description: string; debut: string; fin: string; mode: Mode; espaceId: number | null; lienVisio: string | null; capaciteMax: number; }
export interface GroupCreate { matiereId: number; nom: string; description: string; capaciteMax: number; visibilite: Visibility; }

@Injectable({ providedIn: 'root' })
export class CommunityApi {
  private http = inject(HttpClient);
  readonly actor = signal(localStorage.getItem('campusfind-demo-user') || 'roua.fatnassi');
  private readonly base = '/api/community';

  changeActor(value: string): void {
    const name = value.trim();
    if (!/^[\w@.:-]{3,100}$/.test(name)) throw new Error('Identifiant invalide (3 à 100 caractères).');
    localStorage.setItem('campusfind-demo-user', name);
    this.actor.set(name);
  }

  private options() { return { headers: new HttpHeaders({ 'X-Student-Id': this.actor() }) }; }

  subjects(): Observable<Subject[]> { return this.http.get<Subject[]>(`${this.base}/subjects`); }
  groups(search = '', subjectId?: number): Observable<GroupView[]> {
    const params: Record<string, string> = {};
    if (search) params['search'] = search;
    if (subjectId) params['matiereId'] = String(subjectId);
    return this.http.get<GroupView[]>(`${this.base}/groups`, { ...this.options(), params });
  }
  group(id: number): Observable<GroupView> { return this.http.get<GroupView>(`${this.base}/groups/${id}`, this.options()); }
  createGroup(data: GroupCreate): Observable<GroupView> { return this.http.post<GroupView>(`${this.base}/groups`, data, this.options()); }
  updateGroup(id: number, data: Omit<GroupCreate, 'matiereId'>): Observable<GroupView> {
    return this.http.put<GroupView>(`${this.base}/groups/${id}`, data, this.options());
  }
  archiveGroup(id: number): Observable<GroupView> { return this.http.post<GroupView>(`${this.base}/groups/${id}/archive`, {}, this.options()); }
  joinGroup(id: number): Observable<Membership> { return this.http.post<Membership>(`${this.base}/groups/${id}/join`, {}, this.options()); }
  leaveGroup(id: number): Observable<Membership> { return this.http.post<Membership>(`${this.base}/groups/${id}/leave`, {}, this.options()); }
  members(id: number): Observable<Membership[]> { return this.http.get<Membership[]>(`${this.base}/groups/${id}/members`, this.options()); }
  decideMember(groupId: number, membershipId: number, accepter: boolean): Observable<Membership> {
    return this.http.post<Membership>(`${this.base}/groups/${groupId}/members/${membershipId}/decision`, { accepter }, this.options());
  }
  changeRole(groupId: number, membershipId: number, role: Role): Observable<Membership> {
    return this.http.put<Membership>(`${this.base}/groups/${groupId}/members/${membershipId}/role`, { role }, this.options());
  }
  transferGroup(groupId: number, membershipId: number): Observable<Membership> {
    return this.http.post<Membership>(`${this.base}/groups/${groupId}/members/${membershipId}/transfer`, {}, this.options());
  }
  removeMember(groupId: number, membershipId: number): Observable<Membership> {
    return this.http.post<Membership>(`${this.base}/groups/${groupId}/members/${membershipId}/remove`, {}, this.options());
  }
  messages(groupId: number): Observable<GroupMessage[]> { return this.http.get<GroupMessage[]>(`${this.base}/groups/${groupId}/messages`, this.options()); }
  sendMessage(groupId: number, contenu: string): Observable<GroupMessage> {
    return this.http.post<GroupMessage>(`${this.base}/groups/${groupId}/messages`, { contenu }, this.options());
  }
  updateMessage(id: number, contenu: string): Observable<GroupMessage> {
    return this.http.put<GroupMessage>(`${this.base}/messages/${id}`, { contenu }, this.options());
  }
  deleteMessage(id: number): Observable<void> { return this.http.delete<void>(`${this.base}/messages/${id}`, this.options()); }
  sessions(groupId: number): Observable<SessionView[]> {
    return this.http.get<SessionView[]>(`${this.base}/sessions`, { ...this.options(), params: { groupId } });
  }
  createSession(data: SessionCreate): Observable<SessionView> { return this.http.post<SessionView>(`${this.base}/sessions`, data, this.options()); }
  joinSession(id: number): Observable<unknown> { return this.http.post(`${this.base}/sessions/${id}/join`, {}, this.options()); }
  leaveSession(id: number): Observable<unknown> { return this.http.post(`${this.base}/sessions/${id}/leave`, {}, this.options()); }
  cancelSession(id: number): Observable<SessionView> { return this.http.post<SessionView>(`${this.base}/sessions/${id}/cancel`, {}, this.options()); }
}

export function errorText(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) return 'Connexion au backend impossible. Démarre le service sur le port 8085.';
    return error.error?.message || `Erreur HTTP ${error.status}`;
  }
  return error instanceof Error ? error.message : 'Une erreur est survenue.';
}

export function initials(name: string): string {
  return name.split(/[. _-]+/).filter(Boolean).slice(0, 2).map(p => p[0]?.toUpperCase() || '').join('');
}
