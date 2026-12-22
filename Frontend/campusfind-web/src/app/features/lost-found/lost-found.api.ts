import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Annonce, MessageAnnonce } from './lost-found.models';
import { Session } from '../../core/session';

@Injectable({ providedIn: 'root' })
export class LostFoundApi {
  private http = inject(HttpClient);
  private session = inject(Session);
  private readonly annoncesUrl = '/api/annonces';
  private readonly messagesUrl = '/api/messages';

  toutesLesAnnonces(): Observable<Annonce[]> {
    return this.http.get<Annonce[]>(this.annoncesUrl);
  }

  annonce(id: number): Observable<Annonce> {
    return this.http.get<Annonce>(`${this.annoncesUrl}/${id}`);
  }

  creerAnnonce(
      payload: Partial<Annonce>,
      photos: File[] = []
  ): Observable<Annonce> {
    const formData = this.creerFormData(payload, photos);

    return this.http.post<Annonce>(
        this.annoncesUrl,
        formData
    );
  }

  modifierAnnonce(
      id: number,
      payload: Partial<Annonce>,
      photos: File[] = []
  ): Observable<Annonce> {
    const formData = this.creerFormData(payload, photos);

    return this.http.put<Annonce>(
        `${this.annoncesUrl}/${id}`,
        formData
    );
  }

  supprimerAnnonce(id: number): Observable<void> {
    return this.http.delete<void>(`${this.annoncesUrl}/${id}`);
  }

  messagesParAnnonce(idAnnonce: number): Observable<MessageAnnonce[]> {
    return this.http.get<MessageAnnonce[]>(`${this.messagesUrl}/annonce/${idAnnonce}`);
  }

  tousLesMessages(): Observable<MessageAnnonce[]> {
    return this.http.get<MessageAnnonce[]>(this.messagesUrl);
  }

  ajouterMessage(idAnnonce: number, contenu: string, idExpediteur: number): Observable<MessageAnnonce> {
    return this.http.post<MessageAnnonce>(`${this.messagesUrl}/annonce/${idAnnonce}`, {
      contenu,
      idExpediteur
    });
  }

  modifierMessage(id: number, contenu: string): Observable<MessageAnnonce> {
    return this.http.put<MessageAnnonce>(`${this.messagesUrl}/${id}`, { contenu });
  }

  supprimerMessage(id: number): Observable<void> {
    return this.http.delete<void>(`${this.messagesUrl}/${id}`);
  }

  /** Id numerique User Management de l'etudiant connecte : identite commune (core/session.ts). */
  idUtilisateurConnecte(): number {
    const id = Number(this.session.id());
    if (!Number.isSafeInteger(id) || id <= 0) {
      throw new Error('Vous devez être connecté pour effectuer cette action.');
    }
    return id;
  }

  /** Photo servie par Lost & Found via la Gateway (/uploads/annonces/** -> lost-found-service). */
  urlPhoto(photo: string): string {
    // Chemin relatif ('/uploads/annonces/...') : le proxy Angular l'envoie a la Gateway (port 8090)
    return photo;
  }
  private creerFormData(
      payload: Partial<Annonce>,
      photos: File[]
  ): FormData {
    const formData = new FormData();

    formData.append(
        'annonce',
        new Blob([JSON.stringify(payload)], {
          type: 'application/json'
        })
    );

    photos.forEach(photo => {
      formData.append('photos', photo);
    });

    return formData;
  }
}
