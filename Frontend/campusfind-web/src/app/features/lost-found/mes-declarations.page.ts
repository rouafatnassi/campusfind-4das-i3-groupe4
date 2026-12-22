import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LostFoundApi } from './lost-found.api';
import { Annonce, MessageAnnonce } from './lost-found.models';
import { Ui } from '../../core/ui';

@Component({
  selector: 'app-lf-mes-declarations',
  styleUrl: './lost-found.scss',
  imports: [RouterLink],
  template: `
    <div class="lf-module">
      <header class="lf-heading simple">
        <div><h1>Mes déclarations</h1><p>Retrouvez les annonces que vous avez publiées.</p></div>
        <a class="lf-btn lf-primary" routerLink="/app/objets-perdus/publier">＋ Publier une annonce</a>
      </header>
      <div class="lf-tabs">
        <button [class.active]="onglet() === 'annonces'" (click)="onglet.set('annonces')">Mes annonces <span>{{ annonces().length }}</span></button>
        <button [class.active]="onglet() === 'messages'" (click)="onglet.set('messages')">Messages reçus <span>{{ messagesRecus().length }}</span></button>
      </div>
      @if (chargement()) { <div class="carte vide">Chargement…</div> }
      @else {
        @if (onglet() === 'annonces') {
        <section class="lf-own-list">
          @for (a of annonces(); track a.idAnnonce) {
            <article class="lf-own-card">
              <div class="lf-own-symbol">▣</div>
              <div class="lf-own-info">
                <b>{{ a.titre }}</b><small>{{ date(a.datePublication) }} · {{ a.lieu }}</small>
              </div>
              <span class="lf-status-badge" [class]="'lf-status-badge ' + a.statut">{{ statut(a.statut) }}</span>
              <a class="lf-icon-btn" [routerLink]="['/app/objets-perdus', a.idAnnonce]" title="Consulter">◉</a>
              <a class="lf-icon-btn" [routerLink]="['/app/objets-perdus/publier']" [queryParams]="{ id: a.idAnnonce }" title="Modifier">✎</a>
              <button class="lf-icon-btn lf-delete" (click)="supprimer(a)" title="Supprimer">⌫</button>
            </article>
          } @empty {
            <div class="carte vide">Vous n'avez pas encore publié d'annonce. Publiez votre première déclaration.</div>
          }
        </section>
        } @else {
          <section class="lf-own-list">
            @for (m of messagesRecus(); track m.idMessage) {
              <article class="lf-own-card">
                <div class="lf-own-symbol">✉</div>
                <div class="lf-own-info">
                  <b>{{ m.nomExpediteur }}</b>
                  <small>{{ m.contenu }}</small>
                  <small>{{ date(m.dateEnvoi) }}</small>
                </div>
                @if (m.annonce) {
                  <a class="lf-btn lf-outline" [routerLink]="['/app/objets-perdus', m.annonce.idAnnonce, 'messages']">Ouvrir la discussion</a>
                }
              </article>
            } @empty {
              <div class="carte vide">Aucun message reçu pour vos annonces.</div>
            }
          </section>
        }
      }
    </div>
  `
})
export class MesDeclarationsPage implements OnInit {
  private api = inject(LostFoundApi);
  private ui = inject(Ui);
  annonces = signal<Annonce[]>([]);
  messagesRecus = signal<MessageAnnonce[]>([]);
  onglet = signal<'annonces' | 'messages'>('annonces');
  chargement = signal(true);

  ngOnInit() {
    let id: number;
    try { id = this.api.idUtilisateurConnecte(); }
    catch (e) { this.ui.toast((e as Error).message, 'ko'); this.chargement.set(false); return; }
    this.api.toutesLesAnnonces().subscribe({
      next: all => {
        const miennes = (all ?? []).filter(a => Number(a.idPublieur) === id);
        this.annonces.set(miennes);
        const ids = new Set(miennes.map(a => a.idAnnonce));
        this.api.tousLesMessages().subscribe({
          next: messages => this.messagesRecus.set((messages ?? []).filter(m => !!m.annonce && ids.has(m.annonce.idAnnonce))),
          error: () => {}
        });
        this.chargement.set(false);
      },
      error: () => this.chargement.set(false)
    });
  }
  date(v: string) { return v ? new Date(v).toLocaleDateString('fr-FR') : ''; }
  statut(v: string) { return ({ NON_RECUPERE: 'NON RÉCUPÉRÉ', EN_COURS: 'EN COURS', RECUPERE: 'RÉCUPÉRÉ' } as Record<string, string>)[v] ?? v; }
  async supprimer(a: Annonce) {
    if (!(await this.ui.confirmer(`Supprimer l'annonce « ${a.titre} » ?`, 'Supprimer'))) return;
    this.api.supprimerAnnonce(a.idAnnonce).subscribe({
      next: () => { this.ui.toast('Annonce supprimée'); this.annonces.update(l => l.filter(x => x.idAnnonce !== a.idAnnonce)); }, error: () => {}
    });
  }
}
