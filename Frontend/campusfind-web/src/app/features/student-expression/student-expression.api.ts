import { HttpClient, HttpContext, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SANS_TOAST } from '../../core/erreurs';
import {
  Commentaire,
  CreateCommentRequest,
  CreatePublicationRequest,
  CreateReportRequest,
  ModerateReportRequest,
  PageReponse,
  Publication,
  Reaction,
  Signalement,
  TypeReaction,
  UpdatePublicationRequest
} from './student-expression.models';

@Injectable({ providedIn: 'root' })
export class StudentExpressionApi {
  private readonly http = inject(HttpClient);
  private readonly publicationsUrl = '/api/publications';
  private readonly signalementsUrl = '/api/signalements';

  publications(page: number, size = 20): Observable<PageReponse<Publication>> {
    const params = new HttpParams()
      .set('page', String(page))
      .set('size', String(size))
      .set('sort', 'dateCreation,desc');
    return this.http.get<PageReponse<Publication>>(this.publicationsUrl, {
      params,
      context: this.contexteSansToast()
    });
  }

  creerPublication(request: CreatePublicationRequest): Observable<Publication> {
    const formData = new FormData();
    formData.set('auteurId', String(request.auteurId));
    formData.set('contenu', request.contenu);
    formData.set('estAnonyme', String(request.estAnonyme));
    formData.set('categorie', request.categorie);
    if (request.image) {
      formData.set('image', request.image);
    }
    return this.http.post<Publication>(this.publicationsUrl, formData, {
      context: this.contexteSansToast()
    });
  }

  modifierPublication(id: number, request: UpdatePublicationRequest): Observable<Publication> {
    const formData = new FormData();
    formData.set('contenu', request.contenu);
    formData.set('estAnonyme', String(request.estAnonyme));
    formData.set('categorie', request.categorie);
    formData.set('supprimerImage', String(request.supprimerImage ?? false));
    if (request.image) {
      formData.set('image', request.image);
    }
    return this.http.put<Publication>(`${this.publicationsUrl}/${id}`, formData, {
      context: this.contexteSansToast()
    });
  }

  supprimerPublication(id: number): Observable<void> {
    return this.http.delete<void>(`${this.publicationsUrl}/${id}`, {
      context: this.contexteSansToast()
    });
  }

  commentaires(publicationId: number): Observable<PageReponse<Commentaire>> {
    const params = new HttpParams()
      .set('page', '0')
      .set('size', '100')
      .set('sort', 'dateCreation,asc');
    return this.http.get<PageReponse<Commentaire>>(
      `${this.publicationsUrl}/${publicationId}/commentaires`,
      { params, context: this.contexteSansToast() }
    );
  }

  creerCommentaire(publicationId: number, request: CreateCommentRequest): Observable<Commentaire> {
    return this.http.post<Commentaire>(
      `${this.publicationsUrl}/${publicationId}/commentaires`,
      request,
      { context: this.contexteSansToast() }
    );
  }

  modifierCommentaire(publicationId: number, commentaireId: number, contenu: string): Observable<Commentaire> {
    return this.http.put<Commentaire>(
      `${this.publicationsUrl}/${publicationId}/commentaires/${commentaireId}`,
      { contenu },
      { context: this.contexteSansToast() }
    );
  }

  supprimerCommentaire(publicationId: number, commentaireId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.publicationsUrl}/${publicationId}/commentaires/${commentaireId}`,
      { context: this.contexteSansToast() }
    );
  }

  reactions(publicationId: number): Observable<PageReponse<Reaction>> {
    const params = new HttpParams().set('page', '0').set('size', '100');
    return this.http.get<PageReponse<Reaction>>(
      `${this.publicationsUrl}/${publicationId}/reactions`,
      { params, context: this.contexteSansToast() }
    );
  }

  creerReaction(publicationId: number, utilisateurId: number, type: TypeReaction): Observable<Reaction> {
    return this.http.post<Reaction>(
      `${this.publicationsUrl}/${publicationId}/reactions`,
      { utilisateurId, type },
      { context: this.contexteSansToast() }
    );
  }

  modifierReaction(publicationId: number, utilisateurId: number, type: TypeReaction): Observable<Reaction> {
    return this.http.put<Reaction>(
      `${this.publicationsUrl}/${publicationId}/reactions/${utilisateurId}`,
      { type },
      { context: this.contexteSansToast() }
    );
  }

  supprimerReaction(publicationId: number, utilisateurId: number): Observable<void> {
    return this.http.delete<void>(
      `${this.publicationsUrl}/${publicationId}/reactions/${utilisateurId}`,
      { context: this.contexteSansToast() }
    );
  }

  signaler(request: CreateReportRequest): Observable<Signalement> {
    return this.http.post<Signalement>(this.signalementsUrl, request, {
      context: this.contexteSansToast()
    });
  }

  signalements(page: number, size = 20): Observable<PageReponse<Signalement>> {
    const params = new HttpParams()
      .set('page', String(page))
      .set('size', String(size))
      .set('sort', 'dateCreation,desc');
    return this.http.get<PageReponse<Signalement>>(this.signalementsUrl, {
      params,
      context: this.contexteSansToast()
    });
  }

  modererSignalement(id: number, request: ModerateReportRequest): Observable<Signalement> {
    return this.http.patch<Signalement>(`${this.signalementsUrl}/${id}/moderation`, request, {
      context: this.contexteSansToast()
    });
  }

  messageErreur(error: unknown): string {
    if (!(error instanceof HttpErrorResponse)) {
      return error instanceof Error ? error.message : 'Une erreur est survenue.';
    }

    const body = error.error as { message?: string; detail?: string; title?: string } | null;
    const detail = body?.message || body?.detail || body?.title;
    if (error.status === 0) {
      return 'Le serveur ne répond pas. Vérifiez la Gateway (port 8090) et Expression Service (port 8084).';
    }
    if (error.status === 400) return detail || 'Les données envoyées sont invalides.';
    if (error.status === 401) return 'Votre session a expiré. Reconnectez-vous.';
    if (error.status === 403) return detail || 'Vous n’êtes pas autorisé à effectuer cette action.';
    if (error.status === 404) return detail || 'Ce contenu n’existe plus.';
    if (error.status === 409) return detail || 'Cette action est déjà enregistrée.';
    if (error.status === 502 || error.status === 503) {
      return 'La Gateway ne trouve pas Expression Service. Vérifiez son enregistrement dans Eureka.';
    }
    return detail || (error.status >= 500
      ? 'Expression Service est momentanément indisponible.'
      : 'Une erreur est survenue.');
  }

  private contexteSansToast(): HttpContext {
    return new HttpContext().set(SANS_TOAST, true);
  }
}
