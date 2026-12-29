import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Profil } from '../../core/session';

export type Statut = 'ACTIVE' | 'INACTIVE' | 'SUSPENDED';
export interface Compte extends Profil { role: 'STUDENT' | 'ADMIN'; status: Statut; }

@Injectable({ providedIn: 'root' })
export class AdminApi {
  private http = inject(HttpClient);
  lister() { return this.http.get<Compte[]>('/api/users'); }
  modifier(c: Compte) {
    const { firstName, lastName, pseudo, profilePicture, bio, status } = c;
    return this.http.put<Compte>(`/api/users/${c.id}`, { firstName, lastName, pseudo, profilePicture, bio, status });
  }
}
