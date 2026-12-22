import { Injectable, computed, effect, inject, signal } from '@angular/core';
import { HttpClient, HttpContext, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { SANS_TOAST } from '../../core/erreurs';
import { Session } from '../../core/session';
import {
  AddCommentRequest,
  AddPhotoUrlRequest,
  ChangeStatusRequest,
  CreateIssueRequest,
  CurrentUserInfo,
  IssueComment,
  IssueDetail,
  IssueHistory,
  IssuePhoto,
  IssueStatus,
  IssueSummary,
  IssueType,
  PageResponse,
  StudySpaceOption,
  UpdateIssueRequest
} from './campus-issues.models';

export interface IssueListFilters {
  q?: string;
  status?: IssueStatus | '';
  type?: IssueType | '';
  spaceId?: number | null;
  page?: number;
  size?: number;
  sort?: string;
}

const PHOTOS_PATH_MARKER = '/api/issues/photos/files/';

@Injectable({ providedIn: 'root' })
export class CampusIssuesApi {
  private http = inject(HttpClient);
  private session = inject(Session);
  private readonly baseUrl = '/api/issues';
  private readonly spacesUrl = '/api/study-spaces';

  /** Identité et rôle récupérés directement depuis le backend MS6 (GET /api/issues/me). */
  readonly currentUser = signal<CurrentUserInfo | null>(null);
  readonly currentUserId = computed(() => this.currentUser()?.userId ?? null);
  readonly isAdmin = computed(() => this.currentUser()?.isAdmin ?? false);
  readonly isDemoMode = computed(() => this.currentUser()?.demoMode ?? false);

  constructor() {
    effect(() => {
      // Recharge le rôle quand l'utilisateur connecté change dans la session commune
      const id = this.session.id();
      if (!id) {
        this.currentUser.set(null);
        return;
      }
      this.chargerUtilisateurCourant().subscribe({ error: () => {} });
    });
  }

  chargerUtilisateurCourant(): Observable<CurrentUserInfo> {
    return this.http.get<CurrentUserInfo>(`${this.baseUrl}/me`, {
      context: this.context()
    }).pipe(
      tap(info => this.currentUser.set(info)),
      catchError(err => {
        this.currentUser.set(null);
        throw err;
      })
    );
  }

  // ---------- Signalements ----------
  lister(filters: IssueListFilters = {}): Observable<PageResponse<IssueSummary>> {
    let params = new HttpParams()
      .set('page', String(filters.page ?? 0))
      .set('size', String(filters.size ?? 12))
      .set('sort', filters.sort ?? 'createdAt,desc');

    if (filters.q && filters.q.trim()) params = params.set('q', filters.q.trim());
    if (filters.status) params = params.set('status', filters.status);
    if (filters.type) params = params.set('type', filters.type);
    if (filters.spaceId !== null && filters.spaceId !== undefined) {
      params = params.set('spaceId', String(filters.spaceId));
    }

    return this.http.get<PageResponse<IssueSummary>>(this.baseUrl, {
      params,
      context: this.context()
    });
  }

  detail(id: number): Observable<IssueDetail> {
    return this.http.get<IssueDetail>(`${this.baseUrl}/${id}`, {
      context: this.context()
    });
  }

  creer(req: CreateIssueRequest): Observable<IssueDetail> {
    return this.http.post<IssueDetail>(this.baseUrl, req, {
      context: this.context()
    });
  }

  modifier(id: number, req: UpdateIssueRequest): Observable<IssueDetail> {
    return this.http.put<IssueDetail>(`${this.baseUrl}/${id}`, req, {
      context: this.context()
    });
  }

  supprimer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`, {
      context: this.context()
    });
  }

  changerStatut(id: number, req: ChangeStatusRequest): Observable<IssueDetail> {
    return this.http.patch<IssueDetail>(`${this.baseUrl}/${id}/status`, req, {
      context: this.context()
    });
  }

  // ---------- Photos ----------
  uploaderPhoto(id: number, file: File): Observable<IssuePhoto> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<IssuePhoto>(`${this.baseUrl}/${id}/photos`, formData, {
      context: this.context()
    });
  }

  ajouterPhotoUrl(id: number, req: AddPhotoUrlRequest): Observable<IssuePhoto> {
    return this.http.post<IssuePhoto>(`${this.baseUrl}/${id}/photos`, req, {
      context: this.context()
    });
  }

  supprimerPhoto(id: number, photoId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}/photos/${photoId}`, {
      context: this.context()
    });
  }

  estPhotoLocale(imageUrl: string): boolean {
    return imageUrl.includes(PHOTOS_PATH_MARKER);
  }

  cheminPhotoLocale(imageUrl: string): string {
    const index = imageUrl.indexOf(PHOTOS_PATH_MARKER);
    return index >= 0 ? imageUrl.slice(index) : imageUrl;
  }

  chargerPhotoBlob(imageUrl: string): Observable<Blob> {
    return this.http.get(this.cheminPhotoLocale(imageUrl), {
      responseType: 'blob',
      context: this.context()
    });
  }

  // ---------- Commentaires ----------
  ajouterCommentaire(id: number, req: AddCommentRequest): Observable<IssueComment> {
    return this.http.post<IssueComment>(`${this.baseUrl}/${id}/comments`, req, {
      context: this.context()
    });
  }

  supprimerCommentaire(id: number, commentId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}/comments/${commentId}`, {
      context: this.context()
    });
  }

  // ---------- Historique ----------
  historique(id: number): Observable<IssueHistory[]> {
    return this.http.get<IssueHistory[]>(`${this.baseUrl}/${id}/history`, {
      context: this.context()
    });
  }

  // ---------- Salles (optionnel, via MS2) ----------
  sallesDisponibles(): Observable<StudySpaceOption[]> {
    return this.http.get<StudySpaceOption[]>(this.spacesUrl, {
      context: this.context()
    }).pipe(
      map(list => Array.isArray(list) ? list : []),
      catchError(() => of([]))
    );
  }

  libelleSalle(id: number | null | undefined, salles: StudySpaceOption[]): string {
    if (id === null || id === undefined) return 'Lieu non précisé';
    const match = salles.find(s => s.id === id);
    if (!match) return `Espace n°${id}`;
    const bloc = match.location?.block ? ` · Bloc ${match.location.block}` : '';
    return `${match.name}${bloc}`;
  }

  // ---------- Erreurs ----------
  messageErreur(e: unknown): string {
    if (!(e instanceof HttpErrorResponse)) return (e as Error)?.message || 'Une erreur est survenue.';
    const backend: string | undefined = typeof e.error === 'object' ? (e.error?.message || e.error?.detail) : undefined;
    switch (e.status) {
      case 0: return 'Le serveur ne répond pas. Vérifiez que la Gateway (port 8090) et le service campus-issues (port 8086) sont démarrés.';
      case 400: return backend || 'Données invalides. Vérifiez les champs du formulaire.';
      case 401: return 'Authentification refusée par le service Signalements. Vérifiez que le profil local (demo-mode) est activé ou qu’un jeton valide est fourni.';
      case 403: return backend || 'Action non autorisée pour votre rôle.';
      case 404: return backend || 'Signalement introuvable.';
      case 409: return backend || 'Action impossible : le statut actuel du signalement ne permet pas cette modification.';
      case 413: return 'Fichier trop volumineux (maximum 5 Mo).';
      default: return backend || (e.status >= 500 ? 'Le service Signalements est momentanément indisponible.' : 'Une erreur est survenue.');
    }
  }

  private context(): HttpContext {
    return new HttpContext().set(SANS_TOAST, true);
  }
}
