import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Equipment, Reservation, ReservationRequest, StudySpace, StudySpaceRequest } from './room-reservation.models';
import { Session } from '../../core/session';

@Injectable({ providedIn: 'root' })
export class RoomReservationApi {
  private http = inject(HttpClient);
  private session = inject(Session);
  private readonly sallesUrl = '/api/study-spaces';
  private readonly reservationsUrl = '/api/reservations';

  // ---------- Salles ----------
  salles(): Observable<StudySpace[]> {
    return this.http.get<StudySpace[]>(this.sallesUrl);
  }

  salle(id: number): Observable<StudySpace> {
    return this.http.get<StudySpace>(`${this.sallesUrl}/${id}`);
  }

  // ---------- Salles : administration ----------
  creerSalle(req: StudySpaceRequest): Observable<StudySpace> {
    return this.http.post<StudySpace>(this.sallesUrl, req);
  }

  modifierSalle(id: number, req: StudySpaceRequest): Observable<StudySpace> {
    return this.http.put<StudySpace>(`${this.sallesUrl}/${id}`, req);
  }

  supprimerSalle(id: number): Observable<void> {
    return this.http.delete<void>(`${this.sallesUrl}/${id}`);
  }

  equipements(): Observable<Equipment[]> {
    return this.http.get<Equipment[]>('/api/equipments');
  }

  // ---------- Réservations ----------
  mesReservations(studentId: string): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(`${this.reservationsUrl}/by-student`, { params: { studentId } });
  }

  reservation(id: number): Observable<Reservation> {
    return this.http.get<Reservation>(`${this.reservationsUrl}/${id}`);
  }

  reserver(req: ReservationRequest): Observable<Reservation> {
    return this.http.post<Reservation>(this.reservationsUrl, req);
  }

  annuler(id: number, studentId: string): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.reservationsUrl}/${id}/cancel`, null, { params: { studentId } });
  }

  // ---------- Identité ----------
  /** Id numerique de l'etudiant connecte (string, ex. "1") : identite commune (core/session.ts). */
  idEtudiantConnecte(): string | null {
    return this.session.id() || null;
  }

  /** L'identite vient uniquement de Keycloak : plus de saisie manuelle. */
  definirIdEtudiant(_id: string | number): boolean {
    return false;
  }

  // ---------- Erreurs ----------
  /**
   * Message lisible pour un affichage dans la page.
   * (L'intercepteur commun core/erreurs.ts affiche deja un toast en parallele.)
   */
  messageErreur(e: unknown, objet: 'salle' | 'reservation' = 'reservation'): string {
    if (!(e instanceof HttpErrorResponse)) return (e as Error)?.message || 'Une erreur est survenue.';
    const backend: string | undefined = typeof e.error === 'object' ? e.error?.message : undefined;
    switch (e.status) {
      case 0: return 'Le serveur ne répond pas. Vérifiez que la Gateway (port 8090) est démarrée.';
      case 400: return backend || 'Données invalides : vérifiez la date, les horaires et le nombre de participants.';
      case 401:
      case 403: return 'Accès refusé : vous devez être authentifié pour accéder aux réservations.';
      case 404: return backend || (objet === 'salle' ? 'Salle introuvable.' : 'Réservation introuvable.');
      case 409: return backend || 'Conflit : ce créneau est déjà réservé ou la réservation ne peut plus être modifiée.';
      case 502:
      case 503: return backend || 'Service momentanément indisponible (réservation ou gestion des utilisateurs). Réessayez dans quelques instants.';
      default: return backend || (e.status >= 500 ? 'Erreur interne du service de réservation.' : 'Une erreur est survenue.');
    }
  }
}
