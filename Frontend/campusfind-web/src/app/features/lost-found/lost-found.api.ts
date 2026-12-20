import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Annonce, MessageAnnonce } from './lost-found.models';

@Injectable({ providedIn: 'root' })
export class LostFoundApi {
  private http = inject(HttpClient);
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

  idUtilisateurConnecte(): number {
    const raw = this.safeStorageGet('campusfind-user-id');
    const id = raw ? Number(raw) : NaN;
    if (!Number.isSafeInteger(id) || id <= 0) {
      throw new Error('Identifiant numérique User Management manquant. Configurez campusfind-user-id après la connexion.');
    }
    return id;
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

  private safeStorageGet(key: string): string | null {
    try { return localStorage.getItem(key); } catch { return null; }
  }
}
