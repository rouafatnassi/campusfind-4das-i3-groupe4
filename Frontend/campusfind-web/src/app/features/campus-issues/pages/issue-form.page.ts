import { Component, OnDestroy, OnInit, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { Ui } from '../../../core/ui';
import { CampusIssuesApi } from '../campus-issues.api';
import {
  ISSUE_TYPES,
  IssueDetail,
  IssueType,
  LABEL_ISSUE_TYPE,
  SYMBOL_ISSUE_TYPE,
  StudySpaceOption,
  validateImageFile
} from '../campus-issues.models';

interface PendingFile {
  file: File;
  preview: string;
}

@Component({
  selector: 'app-issue-form',
  imports: [FormsModule, RouterLink],
  styleUrl: '../campus-issues.scss',
  template: `
    <div class="ci-module">
      <a class="retour" [routerLink]="modeEdition() ? [baseRoute(), id()] : [baseRoute(), 'liste']">
        ← {{ modeEdition() ? 'Retour au signalement' : 'Retour aux signalements' }}
      </a>

      <div class="entete">
        <div>
          <h1>{{ modeEdition() ? 'Modifier le signalement' : 'Signaler un problème' }}</h1>
          <p>
            {{ modeEdition()
              ? 'Vous pouvez modifier votre signalement tant que son statut est « Soumis ».'
              : 'Décrivez la panne ou le problème constaté sur le campus pour que l’équipe technique intervienne.' }}
          </p>
        </div>
      </div>

      @if (erreur()) {
        <div class="ci-error" role="alert">{{ erreur() }}</div>
      }

      @if (chargement()) {
        <div class="carte vide">Chargement du signalement…</div>
      } @else if (nonModifiable()) {
        <div class="carte">
          <p class="alerte">
            Ce signalement ne peut plus être modifié car il n'est plus au statut « Soumis » ou ne vous appartient pas.
          </p>
          <div class="ci-form-actions">
            <a class="bouton sec" [routerLink]="[baseRoute(), id()]">Consulter le signalement</a>
          </div>
        </div>
      } @else {
        <div class="ci-form-grid">
          <form class="carte service" (ngSubmit)="enregistrer()" #f="ngForm">
            <div class="champ">
              <span>Type de problème *</span>
              <div class="ci-type-grid">
                @for (t of types; track t) {
                  <button type="button" class="ci-type-choice" [class.on]="type === t" (click)="type = t">
                    <span>{{ symbolesType[t] }}</span>
                    <span>{{ libellesType[t] }}</span>
                  </button>
                }
              </div>
            </div>

            <label class="champ">Titre *
              <input name="title" #titleRef="ngModel" [(ngModel)]="title" required maxlength="200"
                     placeholder="ex. Projecteur en panne en salle B204" />
              <span class="aide">{{ title.length }}/200 caractères</span>
              @if (titleRef.invalid && titleRef.touched) {
                <span class="ci-field-error">Le titre est obligatoire (200 caractères maximum).</span>
              }
            </label>

            <label class="champ">Description détaillée *
              <textarea name="description" #descRef="ngModel" [(ngModel)]="description" required maxlength="4000" rows="5"
                        placeholder="Précisez le symptôme, le moment et tout détail utile pour le diagnostic…"></textarea>
              <span class="aide">{{ description.length }}/4000 caractères</span>
              @if (descRef.invalid && descRef.touched) {
                <span class="ci-field-error">La description est obligatoire (4000 caractères maximum).</span>
              }
            </label>

            @if (salles().length) {
              <label class="champ">Espace / Salle concerné (optionnel)
                <select name="spaceId" [(ngModel)]="spaceId">
                  <option value="">Non précisé</option>
                  @for (sp of salles(); track sp.id) {
                    <option [value]="sp.id">{{ api.libelleSalle(sp.id, salles()) }}</option>
                  }
                </select>
              </label>
            } @else {
              <label class="champ">ID de l'espace concerné (optionnel)
                <input name="spaceId" type="number" min="1" [(ngModel)]="spaceId" placeholder="ex. 4" />
                <span class="aide">La liste des salles n'est pas joignable pour l'instant ; vous pouvez saisir un ID ou laisser vide.</span>
              </label>
            }

            @if (!modeEdition()) {
              <div class="champ">
                <span>Photos justificatives (optionnel)</span>
                <div class="boutons-ligne">
                  <label class="bouton sec petit ci-file-picker">
                    Ajouter des images
                    <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" multiple (change)="ajouterFichiers($event)" />
                  </label>
                </div>
                <span class="aide">Formats acceptés : JPEG, PNG, WEBP, GIF (5 Mo maximum par image).</span>
                @if (erreurPhoto()) {
                  <span class="ci-field-error" role="alert">{{ erreurPhoto() }}</span>
                }

                @if (fichiers().length) {
                  <div class="ci-photo-queue">
                    @for (p of fichiers(); track p.preview; let idx = $index) {
                      <div class="ci-photo-thumb">
                        <img [src]="p.preview" [alt]="p.file.name" />
                        <button type="button" class="ci-photo-remove" (click)="retirerFichier(idx)" title="Retirer">×</button>
                      </div>
                    }
                  </div>
                }
              </div>

              <div class="champ">
                <span>Ou ajouter une photo par URL</span>
                <div class="ci-inline-row">
                  <input name="photoUrl" [(ngModel)]="urlSaisie" placeholder="https://…" />
                  <button type="button" class="sec petit" (click)="ajouterUrl()">Ajouter l'URL</button>
                </div>

                @if (urls().length) {
                  <ul class="aide ci-url-list">
                    @for (u of urls(); track u; let idx = $index) {
                      <li>
                        <span>{{ u }}</span>
                        <button type="button" class="lien rouge" (click)="retirerUrl(idx)">Retirer</button>
                      </li>
                    }
                  </ul>
                }
              </div>
            } @else {
              <p class="aide">Les photos se gèrent directement depuis la page de détail du signalement.</p>
            }

            <div class="ci-form-actions">
              <a class="bouton sec" [routerLink]="modeEdition() ? [baseRoute(), id()] : [baseRoute(), 'liste']">
                Annuler
              </a>
              <button type="submit" [disabled]="f.invalid || envoi()">
                {{ envoi()
                  ? 'Enregistrement…'
                  : (modeEdition() ? 'Enregistrer les modifications' : 'Envoyer le signalement') }}
              </button>
            </div>
          </form>

          <aside class="carte ci-tips">
            <h2>Comment ça marche ?</h2>
            <ul>
              <li>Votre signalement démarre au statut <b>Soumis</b>.</li>
              <li>Tant qu'il est <b>Soumis</b>, vous pouvez le modifier, ajouter ou retirer des photos, ou le supprimer.</li>
              <li>Un administrateur le passe ensuite <b>En cours</b>, puis <b>Résolu</b> ou <b>Rejeté</b> avec une note obligatoire.</li>
              <li>Vous recevez une notification à chaque changement de statut ou nouveau commentaire.</li>
            </ul>
          </aside>
        </div>
      }
    </div>
  `
})
export class IssueFormPage implements OnInit, OnDestroy {
  api = inject(CampusIssuesApi);
  private ui = inject(Ui);
  private router = inject(Router);

  id = input<string>();

  types = ISSUE_TYPES;
  libellesType = LABEL_ISSUE_TYPE;
  symbolesType = SYMBOL_ISSUE_TYPE;

  salles = signal<StudySpaceOption[]>([]);
  modeEdition = signal(false);
  chargement = signal(false);
  envoi = signal(false);
  erreur = signal('');
  erreurPhoto = signal('');
  nonModifiable = signal(false);

  title = '';
  description = '';
  type: IssueType = 'EQUIPMENT';
  spaceId: string | number = '';

  urlSaisie = '';
  urls = signal<string[]>([]);
  fichiers = signal<PendingFile[]>([]);

  ngOnInit() {
    this.api.sallesDisponibles().subscribe(list => this.salles.set(list));
    this.rechargerSiEdition();
  }

  ngOnDestroy() {
    this.fichiers().forEach(p => URL.revokeObjectURL(p.preview));
  }

  rechargerSiEdition() {
    const rawId = this.id();
    if (!rawId) {
      this.modeEdition.set(false);
      return;
    }

    const issueId = Number(rawId);
    if (!Number.isSafeInteger(issueId) || issueId <= 0) {
      this.erreur.set('Identifiant de signalement invalide.');
      return;
    }

    this.modeEdition.set(true);
    this.chargement.set(true);
    this.erreur.set('');
    this.nonModifiable.set(false);

    this.api.detail(issueId).subscribe({
      next: issue => {
        this.chargement.set(false);
        this.hydrater(issue);
      },
      error: e => {
        this.chargement.set(false);
        this.erreur.set(this.api.messageErreur(e));
      }
    });
  }

  ajouterFichiers(event: Event) {
    const inputEl = event.target as HTMLInputElement;
    const files = Array.from(inputEl.files ?? []);
    inputEl.value = '';
    if (!files.length) return;

    const valid: PendingFile[] = [];
    const errors: string[] = [];
    for (const file of files) {
      const err = validateImageFile(file);
      if (err) {
        errors.push(err);
        continue;
      }
      valid.push({ file, preview: URL.createObjectURL(file) });
    }

    this.erreurPhoto.set(errors.join(' '));
    if (errors.length) {
      this.ui.toast(errors[0], 'ko');
    }
    if (valid.length) {
      this.fichiers.update(prev => [...prev, ...valid]);
    }
  }

  retirerFichier(index: number) {
    const target = this.fichiers()[index];
    if (target) URL.revokeObjectURL(target.preview);
    this.fichiers.update(prev => prev.filter((_, i) => i !== index));
  }

  ajouterUrl() {
    const clean = this.urlSaisie.trim();
    if (!clean) return;
    if (clean.length > 1000) {
      this.ui.toast("L'URL ne peut pas dépasser 1000 caractères.", 'ko');
      return;
    }
    if (!/^https?:\/\//i.test(clean) && !clean.startsWith('/')) {
      this.ui.toast("L'URL doit commencer par http:// ou https://.", 'ko');
      return;
    }
    if (!this.urls().includes(clean)) {
      this.urls.update(prev => [...prev, clean]);
    }
    this.urlSaisie = '';
  }

  retirerUrl(index: number) {
    this.urls.update(prev => prev.filter((_, i) => i !== index));
  }

  enregistrer() {
    const cleanTitle = this.title.trim();
    const cleanDesc = this.description.trim();
    if (!cleanTitle || !cleanDesc) {
      this.erreur.set('Le titre et la description sont obligatoires.');
      return;
    }

    const rawSpace = String(this.spaceId ?? '').trim();
    const parsedSpace = rawSpace ? Number(rawSpace) : null;
    const validSpaceId = parsedSpace !== null && Number.isInteger(parsedSpace) && parsedSpace > 0 ? parsedSpace : undefined;

    this.envoi.set(true);
    this.erreur.set('');

    if (this.modeEdition()) {
      const issueId = Number(this.id());
      this.api.modifier(issueId, {
        title: cleanTitle,
        description: cleanDesc,
        type: this.type,
        spaceId: validSpaceId
      }).subscribe({
        next: saved => {
          this.envoi.set(false);
          this.ui.toast('Signalement mis à jour');
          this.router.navigate([this.baseRoute(), saved.id]);
        },
        error: e => {
          this.envoi.set(false);
          this.erreur.set(this.api.messageErreur(e));
        }
      });
      return;
    }

    this.api.creer({
      title: cleanTitle,
      description: cleanDesc,
      type: this.type,
      spaceId: validSpaceId,
      photos: this.urls().length ? this.urls() : undefined
    }).subscribe({
      next: created => {
        const pending = this.fichiers();
        if (!pending.length) {
          this.envoi.set(false);
          this.ui.toast('Signalement envoyé');
          this.router.navigate([this.baseRoute(), created.id]);
          return;
        }

        let failedCount = 0;
        const uploads = pending.map(p =>
          this.api.uploaderPhoto(created.id, p.file).pipe(
            catchError(() => {
              failedCount++;
              return of(null);
            })
          )
        );
        forkJoin(uploads).subscribe(() => {
          this.envoi.set(false);
          if (failedCount > 0) {
            this.ui.toast(`Signalement créé, mais ${failedCount} photo(s) n'ont pas pu être envoyées.`, 'ko');
          } else {
            this.ui.toast('Signalement envoyé');
          }
          this.router.navigate([this.baseRoute(), created.id]);
        });
      },
      error: e => {
        this.envoi.set(false);
        this.erreur.set(this.api.messageErreur(e));
      }
    });
  }

  private hydrater(issue: IssueDetail) {
    this.title = issue.title;
    this.description = issue.description;
    this.type = issue.type;
    this.spaceId = issue.spaceId !== null ? String(issue.spaceId) : '';

    const uid = this.api.currentUserId();
    const isOwner = uid !== null && issue.userId === uid;
    this.nonModifiable.set(issue.status !== 'SUBMITTED' || !isOwner || this.api.isAdmin());
  }

  baseRoute(): string {
    return this.router.url.startsWith('/admin') ? '/admin/signalements' : '/app/signalements';
  }
}
