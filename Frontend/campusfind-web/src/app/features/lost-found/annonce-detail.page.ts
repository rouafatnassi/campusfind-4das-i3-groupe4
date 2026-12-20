
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LostFoundApi } from './lost-found.api';
import { Annonce } from './lost-found.models';
import { Ui } from '../../core/ui';

@Component({
  selector: 'app-lf-annonce-detail',
  standalone: true,
  styleUrl: './lost-found.scss',
  imports: [RouterLink],
  template: `
    <div class="lf-module">

      <a class="retour" routerLink="/app/objets-perdus">
        ← Retour aux annonces
      </a>

      @if (chargement()) {

        <div class="carte vide">Chargement de l'annonce…</div>

      } @else if (annonce(); as a) {

        <div class="lf-detail-grid">

          <section>

            <article class="lf-detail-card">

              @if (a.photos && a.photos.length > 0) {

                <div class="lf-detail-photos">

                  @for (photo of a.photos; track photo) {

                    <img
                      [src]="urlPhoto(photo)"
                      [alt]="a.titre"
                    >

                  }

                </div>

              } @else {

                <div class="lf-detail-placeholder">
                  <span>▣</span>
                  <small>Photo non disponible</small>
                </div>

              }

              <div class="lf-detail-content">

                <div class="lf-inline">

                  <h1>{{ a.titre }}</h1>

                  <span
                    class="lf-status-badge"
                    [class]="'lf-status-badge ' + a.statut"
                  >
                    {{ statut(a.statut) }}
                  </span>

                </div>

                <p>
                  <b>Catégorie :</b>
                  {{ categorie(a.categorie) }}
                </p>

                <p>
                  <b>Lieu :</b>
                  {{ a.lieu }}
                </p>

                <p>
                  <b>Date de publication :</b>
                  {{ date(a.datePublication) }}
                </p>

                <hr>

                <h2>Description</h2>
                <p>{{ a.description }}</p>

              </div>

            </article>

            <div class="lf-detail-actions">

              <a
                class="lf-btn lf-outline"
                [routerLink]="['/app/objets-perdus/publier']"
                [queryParams]="{ id: a.idAnnonce }"
              >
                ✎ Modifier
              </a>

              <button
                class="lf-btn lf-outline lf-delete-action"
                (click)="supprimer(a)"
              >
                ⌫ Supprimer
              </button>

       

            </div>

            <section class="lf-info-card">

              <h2>Informations sur l'annonce</h2>

              <div class="lf-info-grid">

                <div>
                  <small>Type</small>
                  <b>{{ a.type === 'PERDU' ? 'Perdu' : 'Trouvé' }}</b>
                </div>

                <div>
                  <small>Catégorie</small>
                  <b>{{ categorie(a.categorie) }}</b>
                </div>

                <div>
                  <small>Statut</small>
                  <b>{{ statut(a.statut) }}</b>
                </div>

              </div>

            </section>

            <section class="lf-info-card">
  <h2>Publié par</h2>
  <p><b>{{ a.nomPublieur || 'Étudiant' }}</b></p>
  <small class="muet">
    Publié le {{ date(a.datePublication) }}
  </small>
</section>

          </section>

          <aside class="lf-message-preview">

            <h2>Messages</h2>

            <p class="muet">
              Consultez les échanges associés à cette annonce.
            </p>

            <a
              class="lf-btn lf-primary lf-full"
              [routerLink]="['/app/objets-perdus', a.idAnnonce, 'messages']"
            >
              Voir les messages de l'annonce →
            </a>

            @if (a.statut === 'RECUPERE') {

              <div class="lf-notice">
                L'annonce est récupérée :
                l'ajout de nouveaux messages est désactivé.
              </div>

            }

          </aside>

        </div>

      }

    </div>
  `
})
export class AnnonceDetailPage implements OnInit {

  private route = inject(ActivatedRoute);
  private api = inject(LostFoundApi);
  private ui = inject(Ui);
  private router = inject(Router);

  annonce = signal<Annonce | null>(null);
  chargement = signal(true);

  ngOnInit(): void {

    const id = Number(this.route.snapshot.paramMap.get('id'));

    this.api.annonce(id).subscribe({

      next: a => {
        this.annonce.set(a);
        this.chargement.set(false);
      },

      error: () => {
        this.chargement.set(false);
      }

    });
  }

  date(v: string): string {
    return v ? new Date(v).toLocaleDateString('fr-FR') : '';
  }

  categorie(v: string): string {
    return ({
      ELECTRONIQUE: 'Électronique',
      DOCUMENTS: 'Documents',
      VETEMENTS: 'Vêtements',
      ACCESSOIRES: 'Accessoires',
      AUTRE: 'Autre'
    } as Record<string, string>)[v] ?? v;
  }

  statut(v: string): string {
    return ({
      NON_RECUPERE: 'Non récupéré',
      EN_COURS: 'En cours',
      RECUPERE: 'Récupéré'
    } as Record<string, string>)[v] ?? v;
  }

  // Construire l'URL de la photo enregistrée dans le backend
  urlPhoto(photo: string): string {
    return `http://localhost:8083${photo}`;
  }

  async supprimer(a: Annonce): Promise<void> {

    if (!(await this.ui.confirmer(
        `Supprimer l'annonce « ${a.titre} » ?`,
        'Supprimer'
    ))) {
      return;
    }

    this.api.supprimerAnnonce(a.idAnnonce).subscribe({

      next: () => {
        this.ui.toast('Annonce supprimée');
        this.router.navigate(['/app/objets-perdus/annonces']);
      },

      error: () => {}

    });
  }
}
