import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Icone } from '../../../components/icone';
import { depuis, nomAffiche } from '../../../core/format';
import { Session } from '../../../core/session';
import { Ui } from '../../../core/ui';
import { CampusIssuesApi } from '../campus-issues.api';
import {
  ISSUE_STATUSES,
  ISSUE_TYPES,
  IssueStatus,
  IssueSummary,
  IssueType,
  LABEL_ISSUE_STATUS,
  LABEL_ISSUE_TYPE,
  SORT_OPTIONS,
  SYMBOL_ISSUE_TYPE,
  StudySpaceOption
} from '../campus-issues.models';
import { IssueStatusBadge } from '../components/issue-status-badge';

@Component({
  selector: 'app-issues-list',
  imports: [FormsModule, RouterLink, Icone, IssueStatusBadge],
  styleUrl: '../campus-issues.scss',
  template: `
    <div class="ci-module">
      <div class="ci-heading">
        <span class="ci-heading-icon"><app-icone nom="alerte" [taille]="26" /></span>
        <div class="ci-heading-text">
          <h1>
            {{ api.isAdmin() ? 'Signalements du campus' : 'Mes signalements' }}
            @if (api.isAdmin()) {
              <span class="badge violet">Admin</span>
            }
          </h1>
          <p>
            {{ api.isAdmin()
              ? 'Consultez, recherchez, filtrez et traitez les problèmes signalés sur le campus.'
              : 'Signalez une panne ou un problème matériel et suivez son avancement.' }}
          </p>
        </div>
        @if (!api.isAdmin()) {
          <a class="bouton" routerLink="/app/signalements/nouveau">
            <app-icone nom="plus" [taille]="18" /> Signaler un problème
          </a>
        }
      </div>

      <div class="ci-stats">
        <div class="carte stat ci-stat all">
          <b>{{ totalElements() }}</b>
          <span>{{ totalElements() > 1 ? 'signalements trouvés' : 'signalement trouvé' }}</span>
        </div>
        <div class="carte stat ci-stat submitted">
          <b>{{ statsPage().submitted }}</b>
          <span>soumis (page)</span>
        </div>
        <div class="carte stat ci-stat progress">
          <b>{{ statsPage().inProgress }}</b>
          <span>en cours (page)</span>
        </div>
        <div class="carte stat ci-stat resolved">
          <b>{{ statsPage().resolved }}</b>
          <span>résolus (page)</span>
        </div>
        <div class="carte stat ci-stat rejected">
          <b>{{ statsPage().rejected }}</b>
          <span>rejetés (page)</span>
        </div>
      </div>

      <div class="carte">
        <form class="ci-search-row" (ngSubmit)="rechargerDepuisDebut()">
          <div class="ci-search-input">
            <app-icone nom="loupe" [taille]="18" />
            <input name="q" [(ngModel)]="recherche" placeholder="Rechercher par titre ou description…" />
          </div>
          <button type="submit" class="sec">Rechercher</button>
        </form>

        <div class="ci-filters">
          <label class="champ">Statut
            <select name="status" [(ngModel)]="filtreStatut" (ngModelChange)="rechargerDepuisDebut()">
              <option value="">Tous les statuts</option>
              @for (s of statuts; track s) {
                <option [value]="s">{{ libellesStatut[s] }}</option>
              }
            </select>
          </label>

          <label class="champ">Type de problème
            <select name="type" [(ngModel)]="filtreType" (ngModelChange)="rechargerDepuisDebut()">
              <option value="">Tous les types</option>
              @for (t of types; track t) {
                <option [value]="t">{{ symbolesType[t] }} {{ libellesType[t] }}</option>
              }
            </select>
          </label>

          @if (salles().length) {
            <label class="champ">Espace / Salle
              <select name="spaceId" [(ngModel)]="filtreSpaceId" (ngModelChange)="rechargerDepuisDebut()">
                <option value="">Tous les espaces</option>
                @for (sp of salles(); track sp.id) {
                  <option [value]="sp.id">{{ api.libelleSalle(sp.id, salles()) }}</option>
                }
              </select>
            </label>
          } @else {
            <label class="champ">ID d'espace
              <input name="spaceId" type="number" min="1" [(ngModel)]="filtreSpaceId"
                     placeholder="ex. 1" (ngModelChange)="rechargerDepuisDebut()" />
            </label>
          }

          <label class="champ">Trier par
            <select name="sort" [(ngModel)]="tri" (ngModelChange)="rechargerDepuisDebut()">
              @for (opt of optionsTri; track opt.value) {
                <option [value]="opt.value">{{ opt.label }}</option>
              }
            </select>
          </label>

          <button type="button" class="sec" (click)="reinitialiserFiltres()">Réinitialiser</button>
        </div>

        @if (erreur()) {
          <div class="ci-error" role="alert">{{ erreur() }}</div>
        }

        @if (chargement()) {
          <div class="vide">Chargement des signalements…</div>
        } @else if (items().length) {
          <div class="ci-grid">
            @for (issue of items(); track issue.id) {
              <article class="carte ci-card">
                <div class="ci-card-top">
                  <span class="ci-type-pill">
                    <span>{{ symbolesType[issue.type] }}</span>
                    {{ libellesType[issue.type] }}
                  </span>
                  <app-issue-status-badge [status]="issue.status" />
                </div>

                <h2>
                  <a [routerLink]="['/app/signalements', issue.id]">{{ issue.title }}</a>
                </h2>

                <p class="ci-desc">{{ issue.description }}</p>

                <div class="ci-card-meta">
                  <span>📍 {{ api.libelleSalle(issue.spaceId, salles()) }}</span>
                  <span>🕒 {{ dateRelative(issue.createdAt) }}</span>
                  @if (api.isAdmin()) {
                    <span>👤 {{ nom(issue.userId) }}</span>
                  }
                </div>

                <div class="ci-card-footer">
                  <a class="bouton sec petit" [routerLink]="['/app/signalements', issue.id]">
                    {{ api.isAdmin() ? 'Traiter / Détail' : 'Voir le détail' }}
                  </a>
                  @if (peutModifier(issue)) {
                    <div class="actions-droite">
                      <a class="bouton sec petit" [routerLink]="['/app/signalements', issue.id, 'modifier']">Modifier</a>
                      <button type="button" class="danger petit" (click)="supprimer(issue)">Supprimer</button>
                    </div>
                  }
                </div>
              </article>
            }
          </div>

          @if (totalPages() > 1) {
            <div class="ci-pagination">
              <small class="muet">Page {{ page() + 1 }} sur {{ totalPages() }} · {{ totalElements() }} signalements</small>
              <div class="ci-pagination-actions">
                <button type="button" class="sec petit" [disabled]="page() === 0" (click)="allerPage(page() - 1)">
                  Précédent
                </button>
                <button type="button" class="sec petit" [disabled]="page() + 1 >= totalPages()" (click)="allerPage(page() + 1)">
                  Suivant
                </button>
              </div>
            </div>
          }
        } @else if (!erreur()) {
          <div class="vide">
            @if (aFiltresActifs()) {
              <p>Aucun signalement ne correspond à vos critères.</p>
              <button type="button" class="sec petit" (click)="reinitialiserFiltres()">Afficher tout</button>
            } @else if (api.isAdmin()) {
              <p>Aucun signalement enregistré pour le moment.</p>
            } @else {
              <p>Aucun signalement pour le moment. Signalez un premier problème pour en suivre le traitement.</p>
              <a class="bouton petit" routerLink="/app/signalements/nouveau">Signaler un problème</a>
            }
          </div>
        }
      </div>
    </div>
  `
})
export class IssuesListPage implements OnInit {
  api = inject(CampusIssuesApi);
  private session = inject(Session);
  private ui = inject(Ui);

  statuts = ISSUE_STATUSES;
  types = ISSUE_TYPES;
  optionsTri = SORT_OPTIONS;
  libellesStatut = LABEL_ISSUE_STATUS;
  libellesType = LABEL_ISSUE_TYPE;
  symbolesType = SYMBOL_ISSUE_TYPE;
  dateRelative = depuis;
  nom = nomAffiche;

  items = signal<IssueSummary[]>([]);
  salles = signal<StudySpaceOption[]>([]);
  chargement = signal(false);
  erreur = signal('');

  page = signal(0);
  totalPages = signal(0);
  totalElements = signal(0);

  recherche = '';
  filtreStatut: IssueStatus | '' = '';
  filtreType: IssueType | '' = '';
  filtreSpaceId: string | number = '';
  tri = 'createdAt,desc';

  statsPage = computed(() => {
    const list = this.items();
    return {
      submitted: list.filter(i => i.status === 'SUBMITTED').length,
      inProgress: list.filter(i => i.status === 'IN_PROGRESS').length,
      resolved: list.filter(i => i.status === 'RESOLVED').length,
      rejected: list.filter(i => i.status === 'REJECTED').length
    };
  });

  private initialized = false;

  constructor() {
    effect(() => {
      this.session.id();
      if (this.initialized) {
        this.rechargerDepuisDebut();
      }
    });
  }

  ngOnInit() {
    this.initialized = true;
    this.api.sallesDisponibles().subscribe(list => this.salles.set(list));
    this.charger();
  }

  aFiltresActifs(): boolean {
    return Boolean(this.recherche.trim() || this.filtreStatut || this.filtreType || String(this.filtreSpaceId).trim());
  }

  rechargerDepuisDebut() {
    this.page.set(0);
    this.charger();
  }

  reinitialiserFiltres() {
    this.recherche = '';
    this.filtreStatut = '';
    this.filtreType = '';
    this.filtreSpaceId = '';
    this.tri = 'createdAt,desc';
    this.rechargerDepuisDebut();
  }

  allerPage(index: number) {
    this.page.set(index);
    this.charger();
  }

  charger() {
    this.chargement.set(true);
    this.erreur.set('');

    const rawSpace = String(this.filtreSpaceId ?? '').trim();
    const parsedSpace = rawSpace ? Number(rawSpace) : null;
    const spaceId = parsedSpace !== null && Number.isInteger(parsedSpace) && parsedSpace > 0 ? parsedSpace : null;

    this.api.lister({
      q: this.recherche,
      status: this.filtreStatut,
      type: this.filtreType,
      spaceId,
      page: this.page(),
      size: 12,
      sort: this.tri
    }).subscribe({
      next: res => {
        this.chargement.set(false);
        this.items.set(res.content ?? []);
        this.totalPages.set(res.totalPages ?? 0);
        this.totalElements.set(res.totalElements ?? 0);
      },
      error: e => {
        this.chargement.set(false);
        this.items.set([]);
        this.totalPages.set(0);
        this.totalElements.set(0);
        this.erreur.set(this.api.messageErreur(e));
      }
    });
  }

  peutModifier(issue: IssueSummary): boolean {
    const uid = this.api.currentUserId();
    return issue.status === 'SUBMITTED' && !this.api.isAdmin() && uid !== null && issue.userId === uid;
  }

  async supprimer(issue: IssueSummary) {
    const ok = await this.ui.confirmer(`Supprimer le signalement « ${issue.title} » ?`, 'Supprimer');
    if (!ok) return;

    this.api.supprimer(issue.id).subscribe({
      next: () => {
        this.ui.toast('Signalement supprimé');
        this.charger();
      },
      error: e => {
        const msg = this.api.messageErreur(e);
        this.erreur.set(msg);
        this.ui.toast(msg, 'ko');
      }
    });
  }
}
