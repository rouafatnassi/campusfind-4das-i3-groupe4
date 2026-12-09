import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { CommunityApi, errorText, GroupView, SessionView } from '../core/community-api';

interface MySession { item: SessionView; group: GroupView; }

@Component({
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-heading page-heading-split">
      <div><div class="eyebrow"><span class="eyebrow-line"></span> PLANIFIE TES PROGRÈS</div><h1>Mes <span class="highlight">séances.</span></h1>
        <p>Un espace pour organiser tes révisions, apprendre et partager.</p></div>
      <a class="btn btn-primary" routerLink="/groupes">+ Organiser une séance</a>
    </div>
    <div class="agenda-overview"><div class="agenda-overview-mark">▤</div><div><span class="section-kicker">TON AGENDA COLLABORATIF</span><h2>Une date, un groupe, un objectif.</h2><p>Retrouve tous tes rendez-vous de révision en un coup d'œil.</p></div><span class="agenda-art">✴</span></div>

    @if (error) {<div class="alert alert-error">{{error}} <button class="inline-button" (click)="load()">Réessayer</button></div>}
    <div class="results-head"><div><b>{{ upcoming.length }} séance(s)</b><span> à venir</span></div><span>Classées par date</span></div>
    @if (loading) {<div class="skeleton-grid"><span></span><span></span></div>}
    @else if (!sessions.length) {<div class="surface-card empty-state"><span>✧</span><h3>Ton agenda t'attend</h3><p>Rejoins un groupe et participe à ta première séance.</p><a routerLink="/groupes" class="btn btn-primary">Explorer les groupes</a></div>}
    @for (row of sessions; track row.item.seance.id) {
      <article class="agenda-session surface-card">
        <div class="agenda-session-date"><b>{{day(row.item.seance.debut)}}</b><span>{{month(row.item.seance.debut)}}</span></div>
        <div class="agenda-session-body"><div class="agenda-session-top"><span class="subject-tag">{{row.group.groupe.nom}}</span><span class="pill" [class.pill-warn]="row.item.seance.statut === 'PENDING_ROOM'">{{statusName(row.item.seance.statut)}}</span></div>
          <h3>{{row.item.seance.titre}}</h3><p>{{row.item.seance.description || 'Séance de révision collaborative.'}}</p>
          <div class="session-meta"><span>◷ {{dayTime(row.item.seance.debut)}} – {{hour(row.item.seance.fin)}}</span><span>⌖ {{modeName(row.item.seance.mode)}}</span><span>◌ {{row.item.inscrits}}/{{row.item.seance.capaciteMax}} places</span></div>
        </div>
        <div class="agenda-session-actions">
          @if (row.item.maParticipation === 'INSCRIT') {<span class="membership-badge">✓ Inscrit(e)</span>}
          <a class="btn btn-outline btn-small" [routerLink]="['/groupes', row.group.groupe.id]">Voir le groupe ↗</a>
          @if (row.item.seance.statut === 'CONFIRMED' && row.item.maParticipation !== 'INSCRIT') {<button class="btn btn-primary btn-small" (click)="join(row.item.seance.id)">Participer</button>}
          @if (row.item.maParticipation === 'INSCRIT' && row.item.seance.statut === 'CONFIRMED') {<button class="btn btn-ghost btn-small" (click)="leave(row.item.seance.id)">Se désinscrire</button>}
        </div>
      </article>
    }
    @if (!loading && sessions.length) {<div class="agenda-footnote">✦ Les meilleures révisions sont celles qu'on partage.</div>}
  `
})
export class SessionsPage implements OnInit {
  api = inject(CommunityApi);
  loading = true;
  error = '';
  sessions: MySession[] = [];
  get upcoming() { return this.sessions.filter(x => x.item.seance.statut !== 'CANCELLED' && new Date(x.item.seance.debut).getTime() > Date.now()); }
  ngOnInit() { this.load(); }
  async load() {
    this.loading = true; this.error = '';
    try {
      const groups = (await firstValueFrom(this.api.groups())).filter(g => g.monStatut === 'ACTIVE');
      const all = await Promise.all(groups.map(async g => {
        const sessions = await firstValueFrom(this.api.sessions(g.groupe.id));
        return sessions.map(item => ({ item, group: g }));
      }));
      this.sessions = all.flat().sort((a, b) => a.item.seance.debut.localeCompare(b.item.seance.debut));
    } catch (e) { this.error = errorText(e); }
    finally { this.loading = false; }
  }
  async join(id: number) { try { await firstValueFrom(this.api.joinSession(id)); await this.load(); } catch(e) { this.error = errorText(e); } }
  async leave(id: number) { try { await firstValueFrom(this.api.leaveSession(id)); await this.load(); } catch(e) { this.error = errorText(e); } }
  day(date: string) { return new Date(date).toLocaleDateString('fr-FR', { day: '2-digit' }); }
  month(date: string) { return new Date(date).toLocaleDateString('fr-FR', { month: 'short' }).toUpperCase(); }
  hour(date: string) { return new Date(date).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }); }
  dayTime(date: string) { return new Date(date).toLocaleString('fr-FR', { weekday: 'short', hour: '2-digit', minute: '2-digit' }); }
  modeName(v: string) { return v === 'EN_LIGNE' ? 'En ligne' : v === 'PRESENTIEL' ? 'Sur campus' : 'Hybride'; }
  statusName(v: string) { return ({ PENDING_ROOM: 'Salle en attente', CONFIRMED: 'Confirmée', REJECTED: 'Refusée', CANCELLED: 'Annulée', COMPLETED: 'Terminée' } as Record<string, string>)[v] || v; }
}
