import { Component, OnInit, inject, signal } from '@angular/core';
import { StudentExpressionApi } from './student-expression.api';
import { nombrePages, PageReponse, Signalement, StatutSignalement } from './student-expression.models';

@Component({
  selector: 'app-admin-expression',
  styleUrl: './student-expression.scss',
  template: `
    <div class="expr-admin">
      <header class="entete">
        <div>
          <h1>Modération Expression</h1>
          <p>Examinez les signalements de publications et de commentaires.</p>
        </div>
        <button type="button" class="sec" (click)="charger(page())" [disabled]="chargement()">Actualiser</button>
      </header>

      @if (erreur()) {
        <div class="alerte expr-erreur" role="alert">{{ erreur() }}</div>
      }

      @if (chargement()) {
        <div class="carte vide">Chargement des signalements…</div>
      } @else if (signalements().length) {
        <div class="expr-admin-liste">
          @for (signalement of signalements(); track signalement.id) {
            <article class="carte expr-admin-carte">
              <div class="expr-admin-haut">
                <div>
                  <span class="badge" [class.orange]="signalement.statut === 'PENDING'"
                        [class.vert]="signalement.statut === 'RESOLVED'"
                        [class.gris]="signalement.statut === 'DISMISSED'">
                    {{ libelleStatut(signalement.statut) }}
                  </span>
                  <h2>{{ signalement.targetType === 'PUBLICATION' ? 'Publication' : 'Commentaire' }}
                    n°{{ signalement.targetId }}</h2>
                </div>
                <time class="muet">{{ date(signalement.dateCreation) }}</time>
              </div>
              <p class="expr-admin-motif">{{ signalement.motif }}</p>
              <p class="muet">Signalé par l’étudiant n°{{ signalement.auteurId }}</p>

              @if (signalement.statut === 'PENDING') {
                <div class="expr-admin-actions">
                  <button type="button" class="petit" [disabled]="actionEnCours() === signalement.id"
                          (click)="traiter(signalement, 'RESOLVED', true)">
                    Résoudre et masquer le contenu
                  </button>
                  <button type="button" class="sec petit" [disabled]="actionEnCours() === signalement.id"
                          (click)="traiter(signalement, 'RESOLVED', false)">
                    Résoudre sans masquer
                  </button>
                  <button type="button" class="danger petit" [disabled]="actionEnCours() === signalement.id"
                          (click)="traiter(signalement, 'DISMISSED', false)">
                    Rejeter le signalement
                  </button>
                </div>
              }
            </article>
          }
        </div>

        @if (totalPages() > 1) {
          <nav class="expr-pagination" aria-label="Pagination des signalements">
            <span class="muet">Page {{ page() + 1 }} sur {{ totalPages() }}</span>
            <div class="expr-actions">
              <button type="button" class="sec petit" [disabled]="page() === 0"
                      (click)="charger(page() - 1)">Précédent</button>
              <button type="button" class="sec petit" [disabled]="page() + 1 >= totalPages()"
                      (click)="charger(page() + 1)">Suivant</button>
            </div>
          </nav>
        }
      } @else {
        <div class="carte vide">Aucun signalement à afficher.</div>
      }
    </div>
  `
})
export class AdminExpressionPage implements OnInit {
  private readonly api = inject(StudentExpressionApi);
  readonly signalements = signal<Signalement[]>([]);
  readonly chargement = signal(false);
  readonly erreur = signal('');
  readonly page = signal(0);
  readonly totalPages = signal(0);
  readonly actionEnCours = signal<number | null>(null);

  ngOnInit() {
    this.charger();
  }

  charger(page = 0) {
    this.page.set(page);
    this.chargement.set(true);
    this.erreur.set('');
    this.api.signalements(page).subscribe({
      next: (resultat: PageReponse<Signalement>) => {
        this.signalements.set(resultat.content);
        this.totalPages.set(nombrePages(resultat));
        this.chargement.set(false);
      },
      error: error => {
        this.chargement.set(false);
        this.erreur.set(this.api.messageErreur(error));
      }
    });
  }

  traiter(signalement: Signalement, statut: Exclude<StatutSignalement, 'PENDING'>, masquerContenu: boolean) {
    if (this.actionEnCours() !== null) return;
    this.actionEnCours.set(signalement.id);
    this.api.modererSignalement(signalement.id, { statut, masquerContenu }).subscribe({
      next: () => this.charger(this.page()),
      error: error => {
        this.actionEnCours.set(null);
        this.erreur.set(this.api.messageErreur(error));
      },
      complete: () => this.actionEnCours.set(null)
    });
  }

  libelleStatut(statut: StatutSignalement): string {
    return statut === 'PENDING' ? 'À examiner' : statut === 'RESOLVED' ? 'Résolu' : 'Rejeté';
  }

  date(value: string): string {
    return new Date(value).toLocaleString('fr-FR', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }
}
