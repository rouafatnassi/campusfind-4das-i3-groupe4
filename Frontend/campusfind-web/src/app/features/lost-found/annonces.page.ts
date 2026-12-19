
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { LostFoundApi } from './lost-found.api';
import { Annonce } from './lost-found.models';
import { Ui } from '../../core/ui';
import { Icone } from '../../components/icone';

@Component({
  selector: 'app-lf-annonces',
  standalone: true,
  styleUrl: './lost-found.scss',
  imports: [FormsModule, RouterLink, Icone],
  template: `
    <div class="lf-module">

      <header class="lf-heading">
        <div class="lf-heading-icon">
          <app-icone nom="loupe" [taille]="27" />
        </div>

        <div class="lf-heading-text">
          <h1>Objets perdus et trouvés</h1>
          <p>Déclarez, trouvez ou signalez un objet sur le campus.</p>
        </div>

        <a class="lf-btn lf-primary" routerLink="/app/objets-perdus/publier">
          <span>＋</span> Publier une annonce
        </a>
      </header>

      <section class="lf-filters">

        <label class="lf-search">
          <app-icone nom="loupe" />
          <input
            [(ngModel)]="recherche"
            placeholder="Rechercher une annonce…"
            aria-label="Rechercher une annonce"
          >
        </label>

        <label>Type
          <select [(ngModel)]="typeFiltre">
            <option value="">Tous</option>
            <option value="PERDU">Perdu</option>
            <option value="TROUVE">Trouvé</option>
          </select>
        </label>

        <label>Catégorie
          <select [(ngModel)]="categorieFiltre">
            <option value="">Toutes</option>
            @for (c of categories; track c.value) {
              <option [value]="c.value">{{ c.label }}</option>
            }
          </select>
        </label>

        <label>Statut
          <select [(ngModel)]="statutFiltre">
            <option value="">Tous</option>
            <option value="NON_RECUPERE">Non récupéré</option>
            <option value="EN_COURS">En cours</option>
            <option value="RECUPERE">Récupéré</option>
          </select>
        </label>

      </section>

      @if (chargement()) {

        <div class="carte vide">Chargement des annonces…</div>

      } @else if (erreur()) {

        <div class="carte alerte">{{ erreur() }}</div>

      } @else {

        <section class="lf-grid">

          @for (a of annoncesFiltrees(); track a.idAnnonce) {

            <article class="lf-card">

              <div
                class="lf-card-visual"
                [class.lf-found]="a.type === 'TROUVE'"
              >

                <span
                  class="lf-type"
                  [class.lf-type-found]="a.type === 'TROUVE'"
                >
                  {{ a.type === 'PERDU' ? 'PERDU' : 'TROUVÉ' }}
                </span>

                @if (a.photos && a.photos.length > 0) {

                  <img
                    class="lf-card-photo"
                    [src]="urlPhoto(a.photos[0])"
                    [alt]="a.titre"
                  >

                } @else {

                  <span class="lf-visual-symbol">
                    {{ symbole(a.categorie) }}
                  </span>

                }

              </div>

              <div class="lf-card-body">

                <h2>{{ a.titre }}</h2>

                <p class="lf-meta">⌖ {{ a.lieu }}</p>

                <p class="lf-meta">▦ {{ date(a.datePublication) }}</p>

                <span
                  class="lf-status-badge"
                  [class]="'lf-status-badge ' + a.statut"
                >
                  {{ statut(a.statut) }}
                </span>

                <div class="lf-card-actions">

                  <a
                    class="lf-btn lf-outline"
                    [routerLink]="['/app/objets-perdus', a.idAnnonce]"
                  >
                    Voir détails
                  </a>

                  <button
                    class="lf-icon-btn"
                    title="Modifier"
                    aria-label="Modifier"
                    (click)="modifier(a.idAnnonce)"
                  >
                    ✎
                  </button>

                  <button
                    class="lf-icon-btn lf-delete"
                    title="Supprimer"
                    aria-label="Supprimer"
                    (click)="supprimer(a)"
                  >
                    ⌫
                  </button>

                </div>
              </div>

            </article>

          } @empty {

            <div class="carte vide lf-empty">
              Aucune annonce ne correspond à votre recherche.
            </div>

          }

        </section>
      }

    </div>
  `
})
export class AnnoncesPage implements OnInit {

  private api = inject(LostFoundApi);
  private ui = inject(Ui);
  private router = inject(Router);

  annonces = signal<Annonce[]>([]);
  chargement = signal(true);
  erreur = signal('');

  recherche = '';
  typeFiltre = '';
  categorieFiltre = '';
  statutFiltre = '';

  categories = [
    { value: 'ELECTRONIQUE', label: 'Électronique' },
    { value: 'DOCUMENTS', label: 'Documents' },
    { value: 'VETEMENTS', label: 'Vêtements' },
    { value: 'ACCESSOIRES', label: 'Accessoires' },
    { value: 'AUTRE', label: 'Autre' }
  ];

  annoncesFiltrees(): Annonce[] {

    const q = this.recherche.trim().toLocaleLowerCase('fr');

    return this.annonces().filter(a =>
        (!q ||
            `${a.titre} ${a.description} ${a.lieu} ${a.nomPublieur}`
                .toLocaleLowerCase('fr').includes(q)) &&
        (!this.typeFiltre || a.type === this.typeFiltre) &&
        (!this.categorieFiltre || a.categorie === this.categorieFiltre) &&
        (!this.statutFiltre || a.statut === this.statutFiltre)
    );
  }

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {

    this.chargement.set(true);

    this.api.toutesLesAnnonces().subscribe({

      next: data => {
        this.annonces.set(data ?? []);
        this.chargement.set(false);
      },

      error: () => {
        this.erreur.set(
            'Impossible de charger les annonces. Vérifiez la Gateway et le microservice Lost & Found.'
        );
        this.chargement.set(false);
      }

    });
  }

  modifier(id: number): void {
    this.router.navigate(
        ['/app/objets-perdus/publier'],
        { queryParams: { id } }
    );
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
        this.charger();
      },

      error: () => {}

    });
  }

  date(v: string): string {
    return v ? new Date(v).toLocaleDateString('fr-FR') : '';
  }

  statut(v: string): string {
    return ({
      NON_RECUPERE: 'NON RÉCUPÉRÉ',
      EN_COURS: 'EN COURS',
      RECUPERE: 'RÉCUPÉRÉ'
    } as Record<string, string>)[v] ?? v;
  }

  symbole(c: string): string {
    return ({
      ELECTRONIQUE: '⌁',
      DOCUMENTS: '▤',
      VETEMENTS: '◇',
      ACCESSOIRES: '▣',
      AUTRE: '＋'
    } as Record<string, string>)[c] ?? '◇';
  }

  urlPhoto(photo: string): string {
    return `http://localhost:8083${photo}`;
  }
}
