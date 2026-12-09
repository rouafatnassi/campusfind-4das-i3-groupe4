import { Component, inject, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { CommunityApi, errorText, GroupCreate, GroupView, Subject, Visibility } from '../core/community-api';

@Component({
  standalone: true,
  imports: [RouterLink, FormsModule],
  template: `
    <div class="page-heading page-heading-split">
      <div><div class="eyebrow"><span class="eyebrow-line"></span> TROUVE TA COMMUNAUTÉ</div><h1>Groupes <span class="highlight">d'étude.</span></h1>
        <p>Chaque grande réussite commence par une belle rencontre.</p></div>
      <button class="btn btn-primary" type="button" (click)="showCreate = true"><span class="plus">+</span> Créer un groupe</button>
    </div>

    <div class="discover-banner"><div class="discover-symbol">✷</div><div><b>On apprend mieux, ensemble.</b><p>Explore les groupes de ton campus et trouve ceux qui te correspondent.</p></div><span class="discover-deco">● ○ ●</span></div>

    <div class="filter-bar"><div class="search-field"><span>⌕</span><input aria-label="Rechercher un groupe" [(ngModel)]="search" placeholder="Rechercher un groupe ou une matière…" (keyup.enter)="load()"></div>
      <select aria-label="Filtrer par matière" [(ngModel)]="subject" (change)="load()"><option [ngValue]="0">Toutes les matières</option>@for (m of subjects; track m.id) { <option [ngValue]="m.id">{{ m.nom }}</option> }</select>
      <button class="btn btn-filter" type="button" (click)="load()">Rechercher <span>↗</span></button></div>

    <div class="results-head"><div><b>{{ groups.length }} groupes</b><span> disponibles</span></div><span>Explore • Rejoins • Progresse</span></div>
    @if (error) { <div class="alert alert-error">{{error}}</div> }
    @if (loading) { <div class="skeleton-grid"><span></span><span></span><span></span></div> }
    @else if (!groups.length) { <div class="empty-state surface-card"><span>✧</span><h3>Aucun groupe trouvé</h3><p>Essaie d'autres mots ou lance ton propre groupe d'étude.</p><button class="btn btn-primary" type="button" (click)="showCreate = true">Créer mon groupe</button></div> }
    <div class="cards-grid">
      @for (item of groups; track item.groupe.id; let i = $index) {
        <article class="study-card">
          <div class="study-card-top"><div class="study-card-icon" [class]="'study-card-icon t-' + (i % 5)">{{symbols[i % symbols.length]}}</div>
            <span class="pill" [class.pill-lock]="item.groupe.visibilite === 'PRIVE'">{{ item.groupe.visibilite === 'PUBLIC' ? '◉ Public' : '⌁ Privé' }}</span></div>
          <div class="subject-tag">{{ subjectName(item.groupe.matiereId) }}</div>
          <h3>{{item.groupe.nom}}</h3>
          <p class="study-description">{{item.groupe.description || 'Rejoins-nous pour apprendre et réviser ensemble.'}}</p>
          <div class="study-card-bottom"><span>◌ {{item.membresActifs}} / {{item.groupe.capaciteMax}} membres</span>
            @if (item.monStatut === 'ACTIVE') { <span class="membership-badge">✓ Membre</span> }
            @else if (item.monStatut === 'EN_ATTENTE') { <span class="membership-badge pending">◷ En attente</span> }
          </div>
          <a class="card-action" [routerLink]="['/groupes', item.groupe.id]">Voir le groupe <span>↗</span></a>
        </article>
      }
    </div>

    @if (showCreate) {
      <div class="modal-backdrop" (click)="showCreate = false">
        <section class="modal-card" role="dialog" aria-modal="true" aria-labelledby="create-title" (click)="$event.stopPropagation()">
          <div class="modal-head"><div><span class="section-kicker">NOUVELLE AVENTURE</span><h2 id="create-title">Créer un groupe</h2></div><button class="icon-button" type="button" (click)="showCreate = false" aria-label="Fermer">×</button></div>
          <p class="modal-intro">Rassemble des étudiants autour d'une matière qui te passionne.</p>
          <div class="form-fields">
            <label>Nom du groupe <span>*</span><input [(ngModel)]="draft.nom" maxlength="140" placeholder="Ex. Révisions Angular & Spring"></label>
            <label>Matière <span>*</span><select [(ngModel)]="draft.matiereId"><option [ngValue]="0">Sélectionner une matière</option>@for(m of subjects; track m.id){<option [ngValue]="m.id">{{m.nom}}</option>}</select></label>
            <label>Description<textarea [(ngModel)]="draft.description" maxlength="3000" rows="3" placeholder="Présente ton groupe en quelques mots…"></textarea></label>
            <div class="form-row"><label>Capacité max. <span>*</span><input type="number" min="2" max="200" [(ngModel)]="draft.capaciteMax"></label>
              <label>Visibilité <span>*</span><select [(ngModel)]="draft.visibilite"><option value="PUBLIC">Public — accès immédiat</option><option value="PRIVE">Privé — sur approbation</option></select></label></div>
          </div>
          @if (formError) { <div class="alert alert-error">{{formError}}</div> }
          <div class="modal-actions"><button type="button" class="btn btn-ghost" (click)="showCreate = false">Annuler</button><button type="button" class="btn btn-primary" [disabled]="submitting" (click)="create()">{{submitting ? 'Création…' : 'Créer le groupe ↗'}}</button></div>
        </section>
      </div>
    }
  `
})
export class GroupsPage implements OnInit {
  api = inject(CommunityApi);
  router = inject(Router);
  groups: GroupView[] = [];
  subjects: Subject[] = [];
  symbols = ['⌘', '✺', '▧', '◎', '♧'];
  search = '';
  subject = 0;
  showCreate = false;
  submitting = false;
  loading = true;
  error = '';
  formError = '';
  draft: GroupCreate = { matiereId: 0, nom: '', description: '', capaciteMax: 15, visibilite: 'PUBLIC' };

  ngOnInit() { this.load(); }
  async load() {
    this.loading = true; this.error = '';
    try {
      [this.groups, this.subjects] = await Promise.all([
        firstValueFrom(this.api.groups(this.search, this.subject || undefined)), firstValueFrom(this.api.subjects())
      ]);
    } catch (e) { this.error = errorText(e); }
    finally { this.loading = false; }
  }
  subjectName(id: number) { return this.subjects.find(s => s.id === id)?.nom || 'Matière'; }

  async create() {
    if (this.draft.nom.trim().length < 3 || !this.draft.matiereId || this.draft.capaciteMax < 2 || this.draft.capaciteMax > 200) {
      this.formError = 'Complète le nom, la matière et une capacité entre 2 et 200.'; return;
    }
    this.formError = ''; this.submitting = true;
    try {
      const group = await firstValueFrom(this.api.createGroup(this.draft));
      this.showCreate = false;
      await this.router.navigate(['/groupes', group.groupe.id]);
    } catch (e) { this.formError = errorText(e); }
    finally { this.submitting = false; }
  }
}
