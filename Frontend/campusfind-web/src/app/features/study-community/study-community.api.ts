import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Session } from '../../core/session';
import { SANS_TOAST } from '../../core/erreurs';
import {
  Adhesion, GroupeVue, Matiere, MembreProfil, Message, Participation, Role, SalleCampus, SeanceVue, Verification
} from './study-community.models';

/**
 * Appels HTTP de Study Community (MS5).
 * Tout passe par l'API Gateway : proxy Angular /api -> http://localhost:8090 -> lb://study-community-service.
 * L'identite (X-Student-Id) est ajoutee par core/identite.interceptor.ts.
 */
@Injectable({ providedIn: 'root' })
export class StudyCommunityApi {
  private http = inject(HttpClient);
  private base = '/api/community';

  /** Id User Management de l'etudiant connecte (pour savoir si un message ou une seance est "a moi"). */
  readonly etudiant = inject(Session).id;

  // ----- Matieres -----
  matieres(): Observable<Matiere[]> { return this.http.get<Matiere[]>(`${this.base}/subjects?all=true`); }
  creerMatiere(m: Partial<Matiere>) { return this.http.post<Matiere>(`${this.base}/subjects`, m); }
  modifierMatiere(id: number, m: Partial<Matiere>) { return this.http.put<Matiere>(`${this.base}/subjects/${id}`, m); }
  desactiverMatiere(id: number) { return this.http.post<Matiere>(`${this.base}/subjects/${id}/deactivate`, {}); }
  activerMatiere(id: number) { return this.http.post<Matiere>(`${this.base}/subjects/${id}/activate`, {}); }
  supprimerMatiere(id: number) { return this.http.delete<void>(`${this.base}/subjects/${id}`); }

  // ----- Groupes -----
  groupes(search = '', archives = false): Observable<GroupeVue[]> {
    const params: Record<string, string> = { archives: String(archives) };
    if (search) params['search'] = search;
    return this.http.get<GroupeVue[]>(`${this.base}/groups`, { params });
  }
  groupe(id: number) { return this.http.get<GroupeVue>(`${this.base}/groups/${id}`); }
  creerGroupe(g: object) { return this.http.post<GroupeVue>(`${this.base}/groups`, g); }
  modifierGroupe(id: number, g: object) { return this.http.put<GroupeVue>(`${this.base}/groups/${id}`, g); }
  archiverGroupe(id: number) { return this.http.post<GroupeVue>(`${this.base}/groups/${id}/archive`, {}); }
  supprimerGroupe(id: number) { return this.http.delete<void>(`${this.base}/groups/${id}`); }

  // ----- Adhesions -----
  rejoindre(id: number) { return this.http.post<Adhesion>(`${this.base}/groups/${id}/join`, {}); }
  quitter(id: number) { return this.http.post<Adhesion>(`${this.base}/groups/${id}/leave`, {}); }
  membres(id: number) { return this.http.get<Adhesion[]>(`${this.base}/groups/${id}/members`); }
  profil(g: number, m: number) { return this.http.get<MembreProfil>(`${this.base}/groups/${g}/members/${m}/profile`); }
  decider(g: number, m: number, accepter: boolean) {
    return this.http.post<Adhesion>(`${this.base}/groups/${g}/members/${m}/decision`, { accepter });
  }
  changerRole(g: number, m: number, role: Role) {
    return this.http.put<Adhesion>(`${this.base}/groups/${g}/members/${m}/role`, { role });
  }
  transferer(g: number, m: number) { return this.http.post<Adhesion>(`${this.base}/groups/${g}/members/${m}/transfer`, {}); }
  exclure(g: number, m: number) { return this.http.post<Adhesion>(`${this.base}/groups/${g}/members/${m}/remove`, {}); }

  // ----- Messages -----
  messages(g: number) { return this.http.get<Message[]>(`${this.base}/groups/${g}/messages`); }
  envoyer(g: number, contenu: string) { return this.http.post<Message>(`${this.base}/groups/${g}/messages`, { contenu }); }
  modifierMessage(id: number, contenu: string) { return this.http.put<Message>(`${this.base}/messages/${id}`, { contenu }); }
  supprimerMessage(id: number) { return this.http.delete<void>(`${this.base}/messages/${id}`); }

  // ----- Seances -----
  mesSeances() { return this.http.get<SeanceVue[]>(`${this.base}/sessions/mine`); }
  seances(g: number) { return this.http.get<SeanceVue[]>(`${this.base}/sessions`, { params: { groupId: g } }); }
  creerSeance(s: object) { return this.http.post<SeanceVue>(`${this.base}/sessions`, s); }
  modifierSeance(id: number, s: object) { return this.http.put<SeanceVue>(`${this.base}/sessions/${id}`, s); }
  annulerSeance(id: number) { return this.http.post<SeanceVue>(`${this.base}/sessions/${id}/cancel`, {}); }
  terminerSeance(id: number) { return this.http.post<SeanceVue>(`${this.base}/sessions/${id}/complete`, {}); }
  supprimerSeance(id: number) { return this.http.delete<void>(`${this.base}/sessions/${id}`); }

  // ----- Participations -----
  inscrire(id: number) { return this.http.post<Participation>(`${this.base}/sessions/${id}/join`, {}); }
  desinscrire(id: number) { return this.http.post<Participation>(`${this.base}/sessions/${id}/leave`, {}); }
  participants(id: number) { return this.http.get<Participation[]>(`${this.base}/sessions/${id}/participants`); }
  presence(s: number, p: number, statut: 'PRESENT' | 'ABSENT') {
    return this.http.put<Participation>(`${this.base}/sessions/${s}/participants/${p}/presence`, { statut });
  }

  // ----- Salles du campus (lues chez Room Reservation, via la Gateway) -----
  salles() {
    return this.http.get<SalleCampus[]>('/api/study-spaces', { context: new HttpContext().set(SANS_TOAST, true) });
  }

  // ----- Communication synchrone (OpenFeign) : verifier un etudiant (MS1) et une salle (MS2) -----
  verifier(etudiantId: string, salleId: number, debut: string, fin: string) {
    return this.http.get<Verification>(`${this.base}/s6/verifier`, { params: { etudiantId, salleId, debut, fin } });
  }
}
