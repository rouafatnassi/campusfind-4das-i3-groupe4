
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { LostFoundApi } from './lost-found.api';
import {
  Annonce,
  CategorieAnnonce,
  TypeAnnonce,
  StatutAnnonce
} from './lost-found.models';
import { Ui } from '../../core/ui';

@Component({
  selector: 'app-lf-annonce-form',
  standalone: true,
  styleUrl: './lost-found.scss',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="lf-module lf-form-page">

      <a class="retour" routerLink="/app/objets-perdus">
        ← Retour aux annonces
      </a>

      <header class="lf-form-title">
        <span class="lf-heading-icon">＋</span>
        <div>
          <h1>
            {{ annonceId() ? "Modifier l'annonce" : "Publier une annonce" }}
          </h1>
          <p>Décrivez l'objet que vous avez perdu ou trouvé.</p>
        </div>
      </header>

      @if (chargement()) {

        <div class="carte vide">Chargement…</div>

      } @else {

        <form class="lf-form-card" (ngSubmit)="enregistrer()" #f="ngForm">

          <div class="lf-form-grid">

            <div>

              <label class="champ">Type *</label>

              <div class="lf-choice">
                <button
                  type="button"
                  [class.active]="form.type === 'PERDU'"
                  (click)="form.type = 'PERDU'">
                  Perdu
                </button>

                <button
                  type="button"
                  [class.active]="form.type === 'TROUVE'"
                  (click)="form.type = 'TROUVE'">
                  Trouvé
                </button>
              </div>

              <label class="champ">
                Catégorie *
                <select
                  name="categorie"
                  [(ngModel)]="form.categorie"
                  required>
                  <option value="" disabled>
                    Sélectionner une catégorie
                  </option>
                  <option value="ELECTRONIQUE">Électronique</option>
                  <option value="DOCUMENTS">Documents</option>
                  <option value="VETEMENTS">Vêtements</option>
                  <option value="ACCESSOIRES">Accessoires</option>
                  <option value="AUTRE">Autre</option>
                </select>
              </label>

              <label class="champ">
                Titre *
                <input
                  name="titre"
                  [(ngModel)]="form.titre"
                  required
                  maxlength="150"
                  placeholder="Ex : Sac à dos noir">
              </label>

              <label class="champ">
                Description *
                <textarea
                  name="description"
                  [(ngModel)]="form.description"
                  rows="4"
                  required
                  maxlength="2000"
                  placeholder="Décrivez l'objet…">
                </textarea>
              </label>

              <label class="champ">
                Lieu *
                <input
                  name="lieu"
                  [(ngModel)]="form.lieu"
                  required
                  maxlength="180"
                  placeholder="Ex : Bibliothèque">
              </label>

              <label class="champ">
                Date de publication *
                <input
                  name="datePublication"
                  type="date"
                  [(ngModel)]="form.datePublication"
                  required>
              </label>

              @if (annonceId()) {
                <label class="champ">
                  Statut *
                  <select
                    name="statut"
                    [(ngModel)]="form.statut"
                    required>
                    <option value="NON_RECUPERE">Non récupéré</option>
                    <option value="EN_COURS">En cours</option>
                    <option value="RECUPERE">Récupéré</option>
                  </select>
                </label>
              }

            </div>

            <aside class="lf-upload">

              @if (photosExistantes.length > 0) {

                <b>Photos déjà enregistrées</b>

                <div class="lf-upload-preview">
                  @for (photo of photosExistantes; track photo) {
                    <img
                      [src]="urlPhoto(photo)"
                      alt="Photo existante">
                  }
                </div>

              }

              <div class="lf-upload-preview">

                @if (apercus().length > 0) {

                  @for (photo of apercus(); track $index) {
                    <img
                      [src]="photo"
                      alt="Aperçu de la photo">
                  }

                } @else {

                  <span>▧</span>
                  <b>Ajouter des photos</b>
                  <small>Optionnelles</small>

                }

              </div>

              <label class="lf-btn lf-primary lf-file-label">
                Choisir des images
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp,image/gif"
                  multiple
                  (change)="choisirPhoto($event)">
              </label>

              @if (photosSelectionnees.length > 0) {
                <p class="aide">
                  {{ photosSelectionnees.length }}
                  nouvelle(s) photo(s) sélectionnée(s).
                </p>
              }

              <p class="aide">
                Formats acceptés : JPG, PNG, WEBP et GIF.
                Maximum 5 Mo par image.
              </p>

            </aside>

          </div>

          <div class="lf-form-actions">

            <a
              class="lf-btn lf-outline"
              routerLink="/app/objets-perdus">
              Annuler
            </a>

            <button
              class="lf-btn lf-primary"
              type="submit"
              [disabled]="f.invalid || envoi()">

              {{
                envoi()
                  ? 'Enregistrement…'
                  : annonceId()
                    ? 'Enregistrer les modifications'
                    : "Publier l'annonce"
              }}

            </button>

          </div>

        </form>
      }

    </div>
  `
})
export class AnnonceFormPage implements OnInit {

  private api = inject(LostFoundApi);
  private ui = inject(Ui);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  annonceId = signal<number | null>(null);
  chargement = signal(false);
  envoi = signal(false);

  apercus = signal<string[]>([]);

  photosSelectionnees: File[] = [];
  photosExistantes: string[] = [];

  form: {
    type: TypeAnnonce;
    categorie: CategorieAnnonce | '';
    titre: string;
    description: string;
    lieu: string;
    datePublication: string;
    statut: StatutAnnonce;
  } = this.formVide();

  ngOnInit(): void {

    const id = Number(this.route.snapshot.queryParamMap.get('id'));

    if (id > 0) {

      this.annonceId.set(id);
      this.chargement.set(true);

      this.api.annonce(id).subscribe({

        next: a => {

          this.form = {
            type: a.type,
            categorie: a.categorie,
            titre: a.titre,
            description: a.description,
            lieu: a.lieu,
            datePublication: a.datePublication,
            statut: a.statut
          };

          this.photosExistantes = a.photos ?? [];

          this.chargement.set(false);
        },

        error: () => {
          this.chargement.set(false);
          this.ui.toast(
              'Erreur lors du chargement de l’annonce.',
              'ko'
          );
        }

      });
    }
  }

  formVide() {
    return {
      type: 'PERDU' as TypeAnnonce,
      categorie: '' as CategorieAnnonce | '',
      titre: '',
      description: '',
      lieu: '',
      datePublication: new Date().toISOString().slice(0, 10),
      statut: 'NON_RECUPERE' as StatutAnnonce
    };
  }

  choisirPhoto(event: Event): void {

    const input = event.target as HTMLInputElement;
    const fichiers = Array.from(input.files ?? []);

    if (fichiers.length === 0) return;

    for (const file of fichiers) {

      if (![
        'image/jpeg',
        'image/png',
        'image/webp',
        'image/gif'
      ].includes(file.type)) {

        this.ui.toast(
            'Format non accepté. Choisissez JPG, PNG, WEBP ou GIF.',
            'ko'
        );

        input.value = '';
        return;
      }

      if (file.size > 5 * 1024 * 1024) {

        this.ui.toast(
            'Chaque image ne doit pas dépasser 5 Mo.',
            'ko'
        );

        input.value = '';
        return;
      }
    }

    this.photosSelectionnees.push(...fichiers);

    const nouveauxApercus = fichiers.map(file =>
        new Promise<string>((resolve, reject) => {

          const reader = new FileReader();

          reader.onload = () => resolve(String(reader.result));
          reader.onerror = () => reject();

          reader.readAsDataURL(file);
        })
    );

    Promise.all(nouveauxApercus)
        .then(resultats => {
          this.apercus.update(
              anciens => [...anciens, ...resultats]
          );
        })
        .catch(() => {
          this.ui.toast(
              'Impossible de lire une des images.',
              'ko'
          );
        });

    input.value = '';
  }

  urlPhoto(photo: string): string {
    return `http://localhost:8083${photo}`;
  }

  enregistrer(): void {

    let idPublieur: number;

    try {
      idPublieur = this.api.idUtilisateurConnecte();
    } catch (e) {
      this.ui.toast((e as Error).message, 'ko');
      return;
    }

    if (!this.form.categorie) {
      this.ui.toast(
          'Veuillez sélectionner une catégorie.',
          'ko'
      );
      return;
    }

    const payload: Partial<Annonce> = {
      ...this.form,
      categorie: this.form.categorie as CategorieAnnonce,
      idPublieur
    };

    this.envoi.set(true);

    const req = this.annonceId()
        ? this.api.modifierAnnonce(
            this.annonceId()!,
            payload,
            this.photosSelectionnees
        )
        : this.api.creerAnnonce(
            payload,
            this.photosSelectionnees
        );

    req.subscribe({

      next: a => {

        this.envoi.set(false);

        this.ui.toast(
            this.annonceId()
                ? 'Annonce modifiée'
                : 'Annonce publiée'
        );

        this.router.navigate([
          '/app/objets-perdus',
          a.idAnnonce
        ]);
      },

      error: err => {

        this.envoi.set(false);

        console.error(
            'Erreur enregistrement annonce :',
            err
        );

        this.ui.toast(
            'Erreur lors de l’enregistrement de l’annonce.',
            'ko'
        );
      }

    });
  }
}
