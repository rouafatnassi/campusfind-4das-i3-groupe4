import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Avatar } from '../../../components/avatar';
import { Modal } from '../../../components/modal';
import { dateLongue, depuis, nomAffiche } from '../../../core/format';
import { Ui } from '../../../core/ui';
import { CampusIssuesApi } from '../campus-issues.api';
import {
  IssueComment,
  IssueDetail,
  IssueStatus,
  LABEL_ISSUE_STATUS,
  LABEL_ISSUE_TYPE,
  SYMBOL_ISSUE_TYPE,
  StudySpaceOption,
  allowedNextStatuses,
  isFinalStatus,
  validateImageFile
} from '../campus-issues.models';
import { IssuePhotoView } from '../components/issue-photo';
import { IssueStatusBadge } from '../components/issue-status-badge';

@Component({
  selector: 'app-issue-detail',
  imports: [FormsModule, RouterLink, Avatar, Modal, IssueStatusBadge, IssuePhotoView],
  styleUrl: '../campus-issues.scss',
  template: `
    <div class="ci-module">
      <a class="retour" routerLink="../liste">← Retour aux signalements</a>

      @if (erreur()) {
        <div class="ci-error" role="alert">{{ erreur() }}</div>
      }

      @if (chargement()) {
        <div class="carte vide">Chargement du signalement…</div>
      } @else if (issue(); as item) {
        <div class="ci-detail-header">
          <div class="ci-detail-title">
            <div class="ci-card-meta">
              <span class="ci-type-pill">
                <span>{{ symbolesType[item.type] }}</span>
                {{ libellesType[item.type] }}
              </span>
              <app-issue-status-badge [status]="item.status" />
              <span>#{{ item.id }}</span>
            </div>
            <h1>{{ item.title }}</h1>
            <small class="muet">
              Déclaré par {{ nom(item.userId) }} · {{ dateLongueFmt(item.createdAt) }}
            </small>
          </div>

          @if (estProprietaireSoumis()) {
            <div class="ci-detail-actions">
              <a class="bouton sec" [routerLink]="['modifier']">Modifier</a>
              <button type="button" class="danger" (click)="supprimerSignalement(item)">Supprimer</button>
            </div>
          }
        </div>

        <div class="ci-detail-layout">
          <div>
            <!-- Description & métadonnées -->
            <section class="carte service">
              <h2>Description</h2>
              <p class="ci-description-text">{{ item.description }}</p>

              <div class="ci-info-list">
                <div class="ci-info-item">
                  <small>Espace / Salle</small>
                  <b>{{ api.libelleSalle(item.spaceId, salles()) }}</b>
                </div>
                <div class="ci-info-item">
                  <small>Créé le</small>
                  <b>{{ dateLongueFmt(item.createdAt) }}</b>
                </div>
                <div class="ci-info-item">
                  <small>Dernière mise à jour</small>
                  <b>{{ dateLongueFmt(item.updatedAt) }}</b>
                </div>
              </div>
            </section>

            <!-- Photos -->
            <section class="carte">
              <h2>Photos ({{ item.photos.length }})</h2>

              @if (item.photos.length) {
                <div class="ci-gallery">
                  @for (photo of item.photos; track photo.id) {
                    <div class="ci-gallery-item">
                      <div class="ci-gallery-frame">
                        <app-issue-photo [url]="photo.imageUrl" [alt]="item.title" (ouvrir)="photoZoom.set($event)" />
                      </div>
                      <div class="ci-gallery-caption">
                        <span>{{ dateRelative(photo.uploadedAt) }}</span>
                        @if (estProprietaireSoumis()) {
                          <button type="button" class="lien rouge" (click)="supprimerPhoto(item.id, photo.id)">
                            Retirer
                          </button>
                        }
                      </div>
                    </div>
                  }
                </div>
              } @else {
                <p class="muet">Aucune photo jointe à ce signalement.</p>
              }

              @if (estProprietaireSoumis()) {
                <div class="ci-photo-tools">
                  <div class="boutons-ligne" style="margin: 0;">
                    <label class="bouton sec petit ci-file-picker">
                      {{ uploadEnCours() ? 'Envoi…' : 'Importer une photo' }}
                      <input type="file" accept="image/jpeg,image/png,image/webp,image/gif"
                             [disabled]="uploadEnCours()" (change)="uploaderPhoto($event, item.id)" />
                    </label>
                    <small class="muet" style="align-self: center;">JPEG, PNG, WEBP, GIF · max 5 Mo</small>
                  </div>
                  @if (erreurPhoto()) {
                    <span class="ci-field-error" role="alert">{{ erreurPhoto() }}</span>
                  }

                  <form class="ci-inline-row" (ngSubmit)="ajouterPhotoUrl(item.id)">
                    <input name="photoUrl" [(ngModel)]="nouvellePhotoUrl" placeholder="Ou coller l'URL d'une image (https://…)" />
                    <button type="submit" class="sec petit" [disabled]="!nouvellePhotoUrl.trim() || uploadEnCours()">
                      Ajouter l'URL
                    </button>
                  </form>
                </div>
              }
            </section>

            <!-- Commentaires -->
            <section class="carte">
              <h2>Commentaires ({{ item.comments.length }})</h2>

              @if (item.comments.length) {
                <div class="ci-comments-list">
                  @for (c of item.comments; track c.id) {
                    <article class="ci-comment">
                      <app-avatar [id]="'' + c.authorId" [taille]="34" />
                      <div class="ci-comment-body">
                        <div class="ci-comment-meta">
                          <span>
                            <b>{{ nom(c.authorId) }}</b>
                            @if (c.authorId !== item.userId) {
                              <span class="badge violet" style="margin-left: 6px;">Équipe</span>
                            }
                          </span>
                          <span>
                            <small class="muet">{{ dateRelative(c.createdAt) }}</small>
                            @if (peutSupprimerCommentaire(c)) {
                              <button type="button" class="lien rouge" style="margin-left: 10px;"
                                      (click)="supprimerCommentaire(item.id, c.id)">
                                Supprimer
                              </button>
                            }
                          </span>
                        </div>
                        <p>{{ c.content }}</p>
                      </div>
                    </article>
                  }
                </div>
              } @else {
                <p class="muet">Aucun commentaire pour le moment. Posez une question ou ajoutez une précision.</p>
              }

              <form (ngSubmit)="envoyerCommentaire(item.id)">
                <label class="champ">Ajouter un commentaire
                  <textarea name="comment" [(ngModel)]="nouveauCommentaire" rows="3" maxlength="2000"
                            placeholder="Écrivez votre message…"></textarea>
                </label>
                <div class="boutons">
                  <button type="submit" [disabled]="!nouveauCommentaire.trim() || envoiCommentaire()">
                    {{ envoiCommentaire() ? 'Envoi…' : 'Publier le commentaire' }}
                  </button>
                </div>
              </form>
            </section>
          </div>

          <aside>
            <!-- Panneau admin de transition de statut -->
            @if (api.isAdmin()) {
              <section class="carte service">
                <h2>Traitement (Admin)</h2>

                @if (estFinal(item.status)) {
                  <p class="alerte">
                    Ce signalement est finalisé (<b>{{ libellesStatut[item.status] }}</b>). Son statut ne peut plus changer.
                  </p>
                } @else {
                  <form (ngSubmit)="changerStatut(item.id)" #sf="ngForm">
                    <label class="champ">Nouveau statut *
                      <select name="nextStatus" [(ngModel)]="statutCible" required>
                        @for (s of statutsDisponibles(); track s) {
                          <option [value]="s">{{ libellesStatut[s] }}</option>
                        }
                      </select>
                    </label>

                    <label class="champ">Note de suivi *
                      <textarea name="note" #noteRef="ngModel" [(ngModel)]="noteStatut" required rows="3" maxlength="1000"
                                placeholder="Expliquez l'action effectuée ou le motif…"></textarea>
                      <span class="aide">{{ noteStatut.length }}/1000 caractères</span>
                      @if ((noteRef.invalid && noteRef.touched) || (!noteStatut.trim() && noteRef.dirty)) {
                        <span class="ci-field-error">Une note explicative est obligatoire pour changer le statut.</span>
                      }
                    </label>

                    <button type="submit" style="width: 100%;"
                            [disabled]="!statutCible || !noteStatut.trim() || envoiStatut()">
                      {{ envoiStatut() ? 'Mise à jour…' : 'Mettre à jour le statut' }}
                    </button>
                  </form>
                }
              </section>
            }

            <!-- Historique -->
            <section class="carte">
              <h2>Historique des statuts</h2>

              <div class="ci-timeline">
                <div class="ci-timeline-item">
                  <span class="ci-timeline-dot"></span>
                  <div class="ci-timeline-head">
                    <app-issue-status-badge status="SUBMITTED" />
                  </div>
                  <small class="muet">
                    Créé par {{ nom(item.userId) }} · {{ dateLongueFmt(item.createdAt) }}
                  </small>
                </div>

                @for (h of item.history; track h.id) {
                  <div class="ci-timeline-item">
                    <span class="ci-timeline-dot"></span>
                    <div class="ci-timeline-head">
                      @if (h.oldStatus) {
                        <app-issue-status-badge [status]="h.oldStatus" />
                        <span class="muet">→</span>
                      }
                      <app-issue-status-badge [status]="h.newStatus" />
                    </div>
                    @if (h.note) {
                      <p class="ci-timeline-note">{{ h.note }}</p>
                    }
                    <small class="muet">
                      Par {{ nom(h.changedBy) }} · {{ dateLongueFmt(h.changedAt) }}
                    </small>
                  </div>
                }
              </div>
            </section>
          </aside>
        </div>
      }

      <app-modal [ouvert]="!!photoZoom()" titre="Aperçu de la photo" [large]="true" (fermer)="photoZoom.set('')">
        @if (photoZoom()) {
          <img class="ci-lightbox-img" [src]="photoZoom()" alt="Aperçu agrandi" />
        }
      </app-modal>
    </div>
  `
})
export class IssueDetailPage implements OnInit {
  api = inject(CampusIssuesApi);
  private ui = inject(Ui);
  private router = inject(Router);

  id = input.required<string>();

  libellesType = LABEL_ISSUE_TYPE;
  symbolesType = SYMBOL_ISSUE_TYPE;
  libellesStatut = LABEL_ISSUE_STATUS;
  dateLongueFmt = dateLongue;
  dateRelative = depuis;
  nom = nomAffiche;
  estFinal = isFinalStatus;

  issue = signal<IssueDetail | null>(null);
  salles = signal<StudySpaceOption[]>([]);
  chargement = signal(false);
  erreur = signal('');
  erreurPhoto = signal('');

  nouveauCommentaire = '';
  envoiCommentaire = signal(false);

  nouvellePhotoUrl = '';
  uploadEnCours = signal(false);
  photoZoom = signal('');

  statutCible: Exclude<IssueStatus, 'SUBMITTED'> | '' = '';
  noteStatut = '';
  envoiStatut = signal(false);

  statutsDisponibles = computed(() => {
    const current = this.issue();
    return current ? allowedNextStatuses(current.status) : [];
  });

  estProprietaireSoumis = computed(() => {
    const current = this.issue();
    const uid = this.api.currentUserId();
    return !!current && current.status === 'SUBMITTED' && !this.api.isAdmin() && uid !== null && current.userId === uid;
  });

  ngOnInit() {
    this.api.sallesDisponibles().subscribe(list => this.salles.set(list));
    this.charger();
  }

  charger() {
    const issueId = Number(this.id());
    if (!Number.isSafeInteger(issueId) || issueId <= 0) {
      this.erreur.set('Identifiant de signalement invalide.');
      return;
    }

    this.chargement.set(true);
    this.erreur.set('');

    this.api.detail(issueId).subscribe({
      next: detail => {
        this.chargement.set(false);
        this.issue.set(detail);
        const options = allowedNextStatuses(detail.status);
        this.statutCible = options[0] ?? '';
      },
      error: e => {
        this.chargement.set(false);
        this.issue.set(null);
        this.erreur.set(this.api.messageErreur(e));
      }
    });
  }

  async supprimerSignalement(item: IssueDetail) {
    const ok = await this.ui.confirmer(`Supprimer définitivement « ${item.title} » ?`, 'Supprimer');
    if (!ok) return;

    this.api.supprimer(item.id).subscribe({
      next: () => {
        this.ui.toast('Signalement supprimé');
        this.router.navigate([this.baseRoute(), 'liste']);
      },
      error: e => this.notifierErreur(e)
    });
  }

  changerStatut(issueId: number) {
    const note = this.noteStatut.trim();
    if (!this.statutCible || !note) return;

    this.envoiStatut.set(true);
    this.api.changerStatut(issueId, {
      status: this.statutCible,
      note
    }).subscribe({
      next: updated => {
        this.envoiStatut.set(false);
        this.noteStatut = '';
        this.issue.set(updated);
        const options = allowedNextStatuses(updated.status);
        this.statutCible = options[0] ?? '';
        this.ui.toast('Statut mis à jour');
      },
      error: e => {
        this.envoiStatut.set(false);
        this.notifierErreur(e);
      }
    });
  }

  uploaderPhoto(event: Event, issueId: number) {
    const inputEl = event.target as HTMLInputElement;
    const file = inputEl.files?.[0];
    inputEl.value = '';
    if (!file) return;

    const validationError = validateImageFile(file);
    if (validationError) {
      this.erreurPhoto.set(validationError);
      this.ui.toast(validationError, 'ko');
      return;
    }

    this.erreurPhoto.set('');
    this.uploadEnCours.set(true);
    this.api.uploaderPhoto(issueId, file).subscribe({
      next: photo => {
        this.uploadEnCours.set(false);
        this.issue.update(cur => cur ? { ...cur, photos: [...cur.photos, photo] } : cur);
        this.ui.toast('Photo ajoutée');
      },
      error: e => {
        this.uploadEnCours.set(false);
        this.notifierErreur(e);
      }
    });
  }

  ajouterPhotoUrl(issueId: number) {
    const url = this.nouvellePhotoUrl.trim();
    if (!url) return;
    if (!/^https?:\/\//i.test(url) && !url.startsWith('/')) {
      this.ui.toast("L'URL doit commencer par http:// ou https://.", 'ko');
      return;
    }

    this.uploadEnCours.set(true);
    this.api.ajouterPhotoUrl(issueId, { imageUrl: url }).subscribe({
      next: photo => {
        this.uploadEnCours.set(false);
        this.nouvellePhotoUrl = '';
        this.issue.update(cur => cur ? { ...cur, photos: [...cur.photos, photo] } : cur);
        this.ui.toast('Photo ajoutée');
      },
      error: e => {
        this.uploadEnCours.set(false);
        this.notifierErreur(e);
      }
    });
  }

  async supprimerPhoto(issueId: number, photoId: number) {
    const ok = await this.ui.confirmer('Retirer cette photo du signalement ?', 'Retirer');
    if (!ok) return;

    this.api.supprimerPhoto(issueId, photoId).subscribe({
      next: () => {
        this.issue.update(cur => cur ? { ...cur, photos: cur.photos.filter(p => p.id !== photoId) } : cur);
        this.ui.toast('Photo retirée');
      },
      error: e => this.notifierErreur(e)
    });
  }

  peutSupprimerCommentaire(comment: IssueComment): boolean {
    const uid = this.api.currentUserId();
    return this.api.isAdmin() || (uid !== null && comment.authorId === uid);
  }

  envoyerCommentaire(issueId: number) {
    const content = this.nouveauCommentaire.trim();
    if (!content) return;

    this.envoiCommentaire.set(true);
    this.api.ajouterCommentaire(issueId, { content }).subscribe({
      next: comment => {
        this.envoiCommentaire.set(false);
        this.nouveauCommentaire = '';
        this.issue.update(cur => cur ? { ...cur, comments: [...cur.comments, comment] } : cur);
        this.ui.toast('Commentaire publié');
      },
      error: e => {
        this.envoiCommentaire.set(false);
        this.notifierErreur(e);
      }
    });
  }

  async supprimerCommentaire(issueId: number, commentId: number) {
    const ok = await this.ui.confirmer('Supprimer ce commentaire ?', 'Supprimer');
    if (!ok) return;

    this.api.supprimerCommentaire(issueId, commentId).subscribe({
      next: () => {
        this.issue.update(cur => cur ? { ...cur, comments: cur.comments.filter(c => c.id !== commentId) } : cur);
        this.ui.toast('Commentaire supprimé');
      },
      error: e => this.notifierErreur(e)
    });
  }

  private notifierErreur(e: unknown) {
    const msg = this.api.messageErreur(e);
    this.erreur.set(msg);
    this.ui.toast(msg, 'ko');
  }

  private baseRoute(): string {
    return this.router.url.startsWith('/admin') ? '/admin/signalements' : '/app/signalements';
  }
}
