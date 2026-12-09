import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { CommunityApi, errorText, GroupView, SessionView, Subject } from '../core/community-api';

@Component({
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page-heading page-heading-split">
      <div><div class="eyebrow"><span class="eyebrow-line"></span> TON ESPACE DE COLLABORATION</div>
        <h1>Bonjour, <span class="highlight">{{ firstName }} !</span> <span class="greeting">✺</span></h1>
        <p>Prête pour une nouvelle journée de découvertes et de progrès ?</p>
      </div>
      <a class="btn btn-primary" routerLink="/groupes"><span class="plus">+</span> Découvrir un groupe</a>
    </div>

    <section class="hero-banner">
      <div class="hero-content">
        <div class="hero-tag">✦ LA RÉUSSITE SE PARTAGE</div>
        <h2>Les plus belles idées<br>naissent <em>ensemble.</em></h2>
        <p>Rejoins des étudiants qui partagent tes objectifs, organise tes révisions et avance à ton rythme.</p>
        <a routerLink="/groupes" class="hero-action">Explorer la communauté <span>↗</span></a>
      </div>
      <div class="hero-art" aria-hidden="true">
        <span class="art-orbit orbit-one"></span><span class="art-orbit orbit-two"></span>
        <span class="art-dot d1"></span><span class="art-dot d2"></span><span class="art-dot d3"></span>
        <div class="art-center"><span class="art-sparkle">✳</span><span class="art-people">◕ ◕ ◕</span><small>TOGETHER IS BETTER</small></div>
        <span class="art-badge">+ des idées</span><span class="art-badge art-badge-bottom">+ du soutien</span>
      </div>
    </section>

    @if (error) { <div class="alert alert-error">{{ error }} <button class="inline-button" (click)="load()">Réessayer</button></div> }

    <div class="metrics-grid">
      <div class="metric-card"><div class="metric-icon metric-green">◉</div><div><span>Groupes disponibles</span><strong>{{ groups.length }}</strong><small>Des communautés à découvrir</small></div></div>
      <div class="metric-card"><div class="metric-icon metric-blue">♧</div><div><span>Mes groupes</span><strong>{{ myGroups.length }}</strong><small>Tu fais partie de l'aventure</small></div></div>
      <div class="metric-card"><div class="metric-icon metric-orange">▤</div><div><span>Séances à venir</span><strong>{{ nextSessions.length }}</strong><small>Des moments pour progresser</small></div></div>
    </div>

    <div class="dashboard-grid">
      <section class="surface-card featured-groups">
        <div class="section-head"><div><span class="section-kicker">À LA UNE</span><h2>Groupes à découvrir</h2></div><a routerLink="/groupes" class="subtle-link">Voir tous <span>↗</span></a></div>
        @if (loading) { <div class="skeleton-list"><span></span><span></span><span></span></div> }
        @else if (!groups.length) { <div class="empty-state"><span>◉</span><h3>Un nouveau départ</h3><p>Aucun groupe pour le moment. Crée le premier !</p><a routerLink="/groupes" class="btn btn-outline">Créer un groupe</a></div> }
        @for (item of groups.slice(0, 4); track item.groupe.id; let i = $index) {
          <a [routerLink]="['/groupes', item.groupe.id]" class="group-row">
            <div class="group-icon" [class]="'group-icon color-' + (i % 4)">{{ icons[i % icons.length] }}</div>
            <div class="group-row-main"><b>{{ item.groupe.nom }}</b><p>{{ subjectName(item.groupe.matiereId) }} · {{ item.groupe.visibilite === 'PUBLIC' ? 'Public' : 'Privé' }}</p></div>
            <div class="group-row-members"><span>◌</span> {{ item.membresActifs }}/{{ item.groupe.capaciteMax }}</div>
            <span class="row-arrow">↗</span>
          </a>
        }
      </section>

      <section class="surface-card upcoming">
        <div class="section-head"><div><span class="section-kicker">À TON AGENDA</span><h2>Prochaines séances</h2></div><a routerLink="/seances" class="subtle-link">Tout voir <span>↗</span></a></div>
        @if (nextSessions.length) {
          @for (item of nextSessions.slice(0, 3); track item.seance.id) {
            <div class="event-row"><div class="event-date"><b>{{ day(item.seance.debut) }}</b><span>{{ month(item.seance.debut) }}</span></div><div class="event-info"><b>{{item.seance.titre}}</b><span>{{item.seance.mode === 'EN_LIGNE' ? '◎ En ligne' : '⌖ Sur campus'}} · {{ time(item.seance.debut) }}</span></div></div>
          }
        } @else {
          <div class="empty-small"><div class="empty-small-icon">✧</div><b>Ton agenda est libre</b><p>Rejoins un groupe puis organise une séance de révision.</p></div>
        }
        <div class="tip-box"><span>✺</span><p><b>Le savais-tu ?</b><br>Réviser en groupe permet de confronter les idées et de mieux les retenir.</p></div>
      </section>
    </div>
  `
})
export class HomePage implements OnInit {
  api = inject(CommunityApi);
  loading = true;
  error = '';
  groups: GroupView[] = [];
  subjects: Subject[] = [];
  nextSessions: SessionView[] = [];
  icons = ['⌘', '◎', '✦', '◈'];
  get firstName() { const p = this.api.actor().split(/[._-]/)[0]; return p.charAt(0).toUpperCase() + p.slice(1); }
  get myGroups() { return this.groups.filter(g => g.monStatut === 'ACTIVE'); }
  ngOnInit() { this.load(); }
  async load() {
    this.loading = true; this.error = '';
    try {
      [this.groups, this.subjects] = await Promise.all([firstValueFrom(this.api.groups()), firstValueFrom(this.api.subjects())]);
      const lists = await Promise.all(this.myGroups.map(g => firstValueFrom(this.api.sessions(g.groupe.id)).catch(() => [] as SessionView[])));
      this.nextSessions = lists.flat().filter(s => new Date(s.seance.debut).getTime() > Date.now() && s.seance.statut !== 'CANCELLED').sort((a, b) => a.seance.debut.localeCompare(b.seance.debut));
    } catch (e) { this.error = errorText(e); }
    finally { this.loading = false; }
  }
  subjectName(id: number) { return this.subjects.find(s => s.id === id)?.nom || 'Matière'; }
  day(date: string) { return new Date(date).toLocaleDateString('fr-FR', { day: '2-digit' }); }
  month(date: string) { return new Date(date).toLocaleDateString('fr-FR', { month: 'short' }).toUpperCase(); }
  time(date: string) { return new Date(date).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' }); }
}
