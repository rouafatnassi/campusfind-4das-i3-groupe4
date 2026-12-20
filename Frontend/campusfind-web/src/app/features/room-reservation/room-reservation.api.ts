import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Reservation, ReservationRequest, StudySpace } from './room-reservation.models';

/** Cle partagee avec MS3 : id numerique User Management de l'etudiant connecte. */
const CLE_ID_ETUDIANT = 'campusfind-user-id';

@Injectable({ providedIn: 'root' })
export class RoomReservationApi {
  private http = inject(HttpClient);
  private readonly sallesUrl = '/api/study-spaces';
  private readonly reservationsUrl = '/api/reservations';

  // ---------- Salles ----------
  salles(): Observable<StudySpace[]> {
    return this.http.get<StudySpace[]>(this.sallesUrl);
  }

  salle(id: number): Observable<StudySpace> {
    return this.http.get<StudySpace>(`${this.sallesUrl}/${id}`);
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
  /** Id numerique de l'etudiant connecte (string, ex. "1"), ou null s'il n'est pas configure. */
  idEtudiantConnecte(): string | null {
    let raw: string | null = null;
    try { raw = localStorage.getItem(CLE_ID_ETUDIANT); } catch { /* navigation privee */ }
    const id = raw ? Number(raw.trim()) : NaN;
    return Number.isSafeInteger(id) && id > 0 ? String(id) : null;
  }

  definirIdEtudiant(id: string | number): boolean {
    const n = Number(String(id).trim());
    if (!Number.isSafeInteger(n) || n <= 0) return false;
    try { localStorage.setItem(CLE_ID_ETUDIANT, String(n)); } catch { /* navigation privee */ }
    return true;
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
