import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable, forkJoin, map, of, catchError } from 'rxjs';
import { Icone } from '../../components/icone';
import { depuis, nomAffiche } from '../../core/format';
import { Session } from '../../core/session';
import { Ui } from '../../core/ui';
import { StudentExpressionApi } from './student-expression.api';
import {
  CATEGORIES_PUBLICATION,
  CategoriePublication,
  Commentaire,
  CreateCommentRequest,
  LIBELLES_CATEGORIE,
  PageReponse,
  Publication,
  Reaction,
  TYPES_REACTION,
  TypeCibleSignalement,
  TypeReaction,
  nombrePages
} from './student-expression.models';

interface EtatReactions {
  total: number;
  mienne: Reaction | null;
}

interface CibleSignalement {
  type: TypeCibleSignalement;
  id: number;
}

interface ResultatReactions {
  publicationId: number;
  etat: EtatReactions | null;
}

interface ResultatOperationReaction {
  reaction: Reaction | null;
  supprimee: boolean;
}

@Component({
  selector: 'app-student-expression',
  imports: [FormsModule, Icone],
  styleUrl: './student-expression.scss',
  template: `
    <div class="expression">
      <header class="expr-entete">
        <div class="expr-titre">
          <span class="expr-icone"><app-icone nom="megaphone" [taille]="25" /></span>
          <div>
            <h1>Expression étudiante</h1>
            <p>Partagez vos expériences, posez vos questions et entraidez-vous sur le campus.</p>
          </div>
        </div>
      </header>

      <form class="carte service expr-composer" (ngSubmit)="publier()">
          <label class="champ">
            Qu’aimeriez-vous partager ?
            <textarea name="nouveau-contenu" rows="4" maxlength="10000" required
                      [ngModel]="nouveauContenu()" (ngModelChange)="nouveauContenu.set($event)"
                      placeholder="Racontez votre expérience, posez une question ou partagez un conseil…"></textarea>
          </label>
          <label class="champ expr-champ-image">
            Image (facultative)
            <input type="file" name="nouvelle-image" accept="image/*"
                   (change)="nouvelleImage.set($event.target?.files?.[0] ?? null)" />
          </label>
          <div class="expr-composer-pied">
          <div class="expr-composer-options">
            <label class="champ">
              Catégorie
              <select name="nouvelle-categorie" [ngModel]="nouvelleCategorie()"
                      (ngModelChange)="nouvelleCategorie.set($event)">
                @for (categorie of categories; track categorie) {
                  <option [value]="categorie">{{ libellesCategorie[categorie] }}</option>
                }
              </select>
            </label>
            <label class="case expr-anonyme">
              <input type="checkbox" name="nouvelle-anonyme" [ngModel]="nouvelleAnonyme()"
                     (ngModelChange)="nouvelleAnonyme.set($event)" />
              Publier anonymement
            </label>
          </div>
          <button type="submit" [disabled]="!nouveauContenu().trim() || publicationEnCours()">
            <app-icone nom="plus" [taille]="17" /> Publier
          </button>
        </div>
      </form>

      <div class="expr-fil-entete">
        <div>
          <h2>Fil du campus</h2>
          <p class="muet">Les publications les plus récentes en premier.</p>
        </div>
        <label class="expr-filtre">
          <span class="sr-only">Filtrer les catégories de la page</span>
          <select name="filtre-categorie" [ngModel]="filtreCategorie()"
                  (ngModelChange)="filtreCategorie.set($event)">
            <option value="">Toutes les catégories</option>
            @for (categorie of categories; track categorie) {
              <option [value]="categorie">{{ libellesCategorie[categorie] }}</option>
            }
          </select>
        </label>
      </div>

      @if (erreur()) {
        <div class="alerte expr-erreur" role="alert">{{ erreur() }}</div>
      }
      @if (erreurReactions()) {
        <div class="alerte expr-erreur" role="alert">{{ erreurReactions() }}</div>
      }

      @if (chargement()) {
        <div class="carte vide">Chargement des publications…</div>
      } @else if (publicationsFiltrees().length) {
        <div class="expr-liste">
          @for (publication of publicationsFiltrees(); track publication.id) {
            <article class="carte expr-publication">
              <div class="expr-publication-entete">
                <div class="expr-auteur">
                  <span class="expr-avatar" [class.anonyme]="publication.estAnonyme">
                    {{ publication.estAnonyme ? 'A' : initiales(nomAuteur(publication)) }}
                  </span>
                  <div>
                    <strong>{{ nomAuteur(publication) }}</strong>
                    <span class="muet">{{ dateRelative(publication.dateCreation) }}</span>
                  </div>
                </div>
                <span class="badge service">{{ libellesCategorie[publication.categorie] }}</span>
              </div>

              @if (editionId() === publication.id) {
                <form class="expr-edition" (ngSubmit)="sauvegarderPublication(publication)">
                  <label class="champ">
                    Votre publication
                    <textarea [name]="'edition-' + publication.id" rows="4" maxlength="10000" required
                              [ngModel]="contenuEdition()" (ngModelChange)="contenuEdition.set($event)"></textarea>
                  </label>
                  <div class="expr-composer-pied">
                  <div class="expr-composer-options">
                    <label class="champ">
                      Catégorie
                      <select [name]="'categorie-edition-' + publication.id" [ngModel]="categorieEdition()"
                              (ngModelChange)="categorieEdition.set($event)">
                        @for (categorie of categories; track categorie) {
                          <option [value]="categorie">{{ libellesCategorie[categorie] }}</option>
                        }
                      </select>
                    </label>
                    <label class="case expr-anonyme">
                      <input type="checkbox" [name]="'anonyme-edition-' + publication.id"
                             [ngModel]="anonymeEdition()" (ngModelChange)="anonymeEdition.set($event)" />
                      Publier anonymement
                    </label>
                    @if (publication.imageUrl) {
                      <label class="case expr-anonyme">
                        <input type="checkbox" [name]="'supprimer-image-edition-' + publication.id"
                               [ngModel]="supprimerImageEdition()" (ngModelChange)="supprimerImageEdition.set($event)" />
                        Retirer l’image
                      </label>
                    }
                    <label class="champ expr-champ-image">
                      Remplacer l’image
                      <input type="file" [name]="'nouvelle-image-edition-' + publication.id" accept="image/*"
                             (change)="nouvelleImageEdition.set($event.target?.files?.[0] ?? null)" />
                    </label>
                  </div>
                    <div class="expr-actions">
                      <button type="button" class="sec petit" (click)="editionId.set(null)">Annuler</button>
                      <button type="submit" class="petit"
                              [disabled]="!contenuEdition().trim() || publicationEnCours()">
                        Enregistrer
                      </button>
                    </div>
                  </div>
                </form>
              } @else {
                <p class="expr-contenu">{{ publication.contenu }}</p>
              }

              @if (publication.imageUrl) {
                <img [src]="publication.imageUrl" alt="Image de la publication"
                     class="expr-image-publication" />
              }

              <div class="expr-reactions" aria-label="Réactions">
                @for (option of typesReaction; track option.type) {
                  <button type="button" class="sec petit expr-reaction"
                          [class.actif]="reactions()[publication.id]?.mienne?.type === option.type"
                          [attr.aria-pressed]="reactions()[publication.id]?.mienne?.type === option.type"
                          [disabled]="reactionEnCours() === publication.id || !reactions()[publication.id]"
                          (click)="reagir(publication, option.type)">
                    <span aria-hidden="true">{{ option.symbole }}</span> {{ option.libelle }}
                  </button>
                }
                @if (reactions()[publication.id]; as etat) {
                  <span class="muet expr-total-reactions">
                    {{ etat.total }} réaction{{ etat.total > 1 ? 's' : '' }}
                  </span>
                }
              </div>

              <div class="expr-actions-publication">
                <button type="button" class="lien" (click)="basculerCommentaires(publication)">
                  {{ commentairesOuverts() === publication.id ? 'Masquer les réponses' : 'Commentaires et réponses' }}
                  @if (commentaires()[publication.id]; as liste) {
                    <span class="compteur">{{ liste.length }}</span>
                  }
                </button>
                <div class="expr-actions">
                  @if (peutGererPublication(publication)) {
                    <button type="button" class="lien" (click)="commencerEdition(publication)">Modifier</button>
                    <button type="button" class="lien rouge" (click)="supprimerPublication(publication)">Supprimer</button>
                  }
                  <button type="button" class="lien rouge"
                          (click)="ouvrirSignalement('PUBLICATION', publication.id)">Signaler</button>
                </div>
              </div>

              @if (signalementOuvert('PUBLICATION', publication.id)) {
                <form class="expr-signalement" (ngSubmit)="envoyerSignalement()">
                  <label class="champ">
                    Pourquoi signalez-vous cette publication ?
                    <input [name]="'motif-publication-' + publication.id" required maxlength="255"
                           [ngModel]="motifSignalement()" (ngModelChange)="motifSignalement.set($event)"
                           placeholder="Décrivez brièvement le problème" />
                  </label>
                  <div class="expr-actions">
                    <button type="button" class="sec petit" (click)="annulerSignalement()">Annuler</button>
                    <button type="submit" class="danger petit"
                            [disabled]="!motifSignalement().trim() || signalementEnCours()">
                      Envoyer le signalement
                    </button>
                  </div>
                </form>
              }

              @if (commentairesOuverts() === publication.id) {
                <section class="expr-commentaires"
                         [attr.aria-label]="'Commentaires de la publication ' + publication.id">
                  @if (commentairesEnChargement() === publication.id) {
                    <p class="muet">Chargement des commentaires…</p>
                  } @else if (erreurCommentaires()) {
                    <div class="alerte expr-erreur" role="alert">{{ erreurCommentaires() }}</div>
                    <button type="button" class="sec petit" (click)="chargerCommentaires(publication.id, true)">
                      Réessayer
                    </button>
                  } @else {
                    @for (commentaire of commentaires()[publication.id] ?? []; track commentaire.id) {
                      <article class="expr-commentaire"
                               [class.expr-reponse]="commentaire.parentCommentaireId !== null"
                                [style.margin-left.px]="indentation(commentaire, commentaires()[publication.id] ?? [])">
                        <div class="expr-commentaire-entete">
                          <strong>{{ nomAffiche(commentaire.auteurId) }}</strong>
                          <span class="muet">{{ dateRelative(commentaire.dateCreation) }}</span>
                        </div>

                        @if (commentaireEditionId() === commentaire.id) {
                          <form class="expr-edition-commentaire"
                                (ngSubmit)="sauvegarderCommentaire(publication.id, commentaire)">
                            <label class="sr-only" [for]="'edition-commentaire-' + commentaire.id">
                              Modifier le commentaire
                            </label>
                            <textarea [id]="'edition-commentaire-' + commentaire.id"
                                      [name]="'edition-commentaire-' + commentaire.id" rows="2" maxlength="10000" required
                                      [ngModel]="contenuCommentaireEdition()"
                                      (ngModelChange)="contenuCommentaireEdition.set($event)"></textarea>
                            <div class="expr-actions">
                              <button type="button" class="sec petit" (click)="commentaireEditionId.set(null)">Annuler</button>
                              <button type="submit" class="petit"
                                      [disabled]="!contenuCommentaireEdition().trim()">Enregistrer</button>
                            </div>
                          </form>
                        } @else {
                          <p>{{ commentaire.contenu }}</p>
                        }

                        @if (!commentaire.parentCommentaireId) {
                          <span class="expr-reponse-label">Commentaire</span>
                        } @else {
                          <span class="expr-reponse-label">Réponse à {{ nomParent(commentaire, commentaires()[publication.id] ?? []) }}</span>
                        }

                        <div class="expr-commentaire-actions">
                          <button type="button" class="lien"
                                  (click)="repondreA.set(commentaire.id)">Répondre</button>
                          @if (commentaire.auteurId === idEtudiant()) {
                            <button type="button" class="lien"
                                    (click)="commencerEditionCommentaire(commentaire)">Modifier</button>
                            <button type="button" class="lien rouge"
                                    (click)="supprimerCommentaire(publication.id, commentaire)">Supprimer</button>
                          }
                          <button type="button" class="lien rouge"
                                  (click)="ouvrirSignalement('COMMENT', commentaire.id)">Signaler</button>
                        </div>

                        @if (repondreA() === commentaire.id) {
                          <form class="expr-form-commentaire expr-form-reponse"
                                (ngSubmit)="envoyerCommentaire(publication.id, commentaire.id)">
                            <label class="sr-only" [for]="'reponse-' + commentaire.id">Votre réponse</label>
                            <textarea [id]="'reponse-' + commentaire.id" [name]="'reponse-' + commentaire.id"
                                      rows="2" maxlength="10000" required
                                      [ngModel]="brouillonReponse(commentaire.id)"
                                      (ngModelChange)="definirBrouillonReponse(commentaire.id, $event)"
                                      placeholder="Écrire une réponse…"></textarea>
                            <div class="expr-actions">
                              <button type="button" class="sec petit" (click)="repondreA.set(null)">Annuler</button>
                              <button type="submit" class="petit"
                                      [disabled]="!brouillonReponse(commentaire.id).trim() || commentaireEnCours()">
                                Répondre
                              </button>
                            </div>
                          </form>
                        }

                        @if (signalementOuvert('COMMENT', commentaire.id)) {
                          <form class="expr-signalement" (ngSubmit)="envoyerSignalement()">
                            <label class="champ">
                              Pourquoi signalez-vous ce commentaire ?
                              <input [name]="'motif-commentaire-' + commentaire.id" required maxlength="255"
                                     [ngModel]="motifSignalement()" (ngModelChange)="motifSignalement.set($event)"
                                     placeholder="Décrivez brièvement le problème" />
                            </label>
                            <div class="expr-actions">
                              <button type="button" class="sec petit" (click)="annulerSignalement()">Annuler</button>
                              <button type="submit" class="danger petit"
                                      [disabled]="!motifSignalement().trim() || signalementEnCours()">
                                Envoyer le signalement
                              </button>
                            </div>
                          </form>
                        }
                      </article>
                    } @empty {
                      <p class="muet">Aucun commentaire pour le moment. Lancez la conversation.</p>
                    }

                    <form class="expr-form-commentaire" (ngSubmit)="envoyerCommentaire(publication.id)">
                      <label class="sr-only" [for]="'commentaire-' + publication.id">Ajouter un commentaire</label>
                      <textarea [id]="'commentaire-' + publication.id" [name]="'commentaire-' + publication.id"
                                rows="2" maxlength="10000" required
                                [ngModel]="brouillonCommentaire(publication.id)"
                                (ngModelChange)="definirBrouillonCommentaire(publication.id, $event)"
                                placeholder="Écrire un commentaire…"></textarea>
                      <button type="submit" class="petit"
                              [disabled]="!brouillonCommentaire(publication.id).trim() || commentaireEnCours()">
                        Commenter
                      </button>
                    </form>
                  }
                </section>
              }
            </article>
          }
        </div>

        @if (totalPages() > 1) {
          <nav class="expr-pagination" aria-label="Pagination des publications">
            <span class="muet">Page {{ page() + 1 }} sur {{ totalPages() }}</span>
            <div class="expr-actions">
              <button type="button" class="sec petit" [disabled]="page() === 0"
                      (click)="chargerPublications(page() - 1)">Précédent</button>
              <button type="button" class="sec petit" [disabled]="page() + 1 >= totalPages()"
                      (click)="chargerPublications(page() + 1)">Suivant</button>
            </div>
          </nav>
        }
      } @else if (!erreur()) {
        <div class="carte vide">
          @if (filtreCategorie()) {
            Aucune publication de cette catégorie sur cette page.
          } @else {
            Aucune publication pour le moment. Soyez le premier à partager une idée ou une expérience.
          }
        </div>
      }
    </div>
  `
})
export class StudentExpressionPage implements OnInit {
  private readonly api = inject(StudentExpressionApi);
  private readonly session = inject(Session);
  private readonly ui = inject(Ui);

  readonly categories = CATEGORIES_PUBLICATION;
  readonly libellesCategorie = LIBELLES_CATEGORIE;
  readonly typesReaction = TYPES_REACTION;
  readonly dateRelative = depuis;
  readonly nomAffiche = nomAffiche;
  readonly idEtudiant = computed(() => this.session.profil()?.id ?? null);
  readonly publications = signal<Publication[]>([]);
  readonly publicationsFiltrees = computed(() => {
    const categorie = this.filtreCategorie();
    return categorie ? this.publications().filter(publication => publication.categorie === categorie) : this.publications();
  });
  readonly reactions = signal<Record<number, EtatReactions>>({});
  readonly commentaires = signal<Record<number, Commentaire[]>>({});
  readonly chargement = signal(false);
  readonly erreur = signal('');
  readonly erreurReactions = signal('');
  readonly erreurCommentaires = signal('');
  readonly commentairesEnChargement = signal<number | null>(null);
  readonly publicationEnCours = signal(false);
  readonly reactionEnCours = signal<number | null>(null);
  readonly commentaireEnCours = signal(false);
  readonly commentairesOuverts = signal<number | null>(null);
  readonly editionId = signal<number | null>(null);
  readonly commentaireEditionId = signal<number | null>(null);
  readonly contenuCommentaireEdition = signal('');
  readonly repondreA = signal<number | null>(null);
  readonly cibleSignalement = signal<CibleSignalement | null>(null);
  readonly motifSignalement = signal('');
  readonly signalementEnCours = signal(false);
  readonly nouveauContenu = signal('');
  readonly nouvelleCategorie = signal<CategoriePublication>('DISCUSSION');
  readonly nouvelleAnonyme = signal(false);
  readonly nouvelleImage = signal<File | null>(null);
  readonly filtreCategorie = signal<CategoriePublication | ''>('');
  readonly contenuEdition = signal('');
  readonly categorieEdition = signal<CategoriePublication>('DISCUSSION');
  readonly anonymeEdition = signal(false);
  readonly nouvelleImageEdition = signal<File | null>(null);
  readonly supprimerImageEdition = signal(false);
  readonly page = signal(0);
  readonly totalPages = signal(0);
  private readonly commentairesBrouillons = signal<Record<number, string>>({});
  private readonly reponsesBrouillons = signal<Record<number, string>>({});

  ngOnInit() {
    this.chargerPublications();
  }

  initiales(nom: string): string {
    const morceaux = nom.trim().split(/\s+/).filter(Boolean);
    return ((morceaux[0]?.[0] ?? 'E') + (morceaux[1]?.[0] ?? '')).toUpperCase();
  }

  nomAuteur(publication: Publication): string {
    return publication.estAnonyme || publication.auteurId === null
      ? 'Étudiant anonyme'
      : publication.auteurId === this.idEtudiant()
        ? this.session.nom()
        : nomAffiche(publication.auteurId);
  }

  peutGererPublication(publication: Publication): boolean {
    const id = this.idEtudiant();
    return publication.estMienne === true || (id !== null && publication.auteurId === id);
  }

  profondeur(commentaire: Commentaire, liste: Commentaire[]): number {
    const parId = new Map(liste.map(item => [item.id, item]));
    let niveau = 0;
    let parentId = commentaire.parentCommentaireId;
    const visites = new Set<number>();
    while (parentId !== null && !visites.has(parentId)) {
      visites.add(parentId);
      niveau++;
      parentId = parId.get(parentId)?.parentCommentaireId ?? null;
    }
    return niveau;
  }

  indentation(commentaire: Commentaire, liste: Commentaire[]): number {
    return Math.min(this.profondeur(commentaire, liste), 4) * 18;
  }

  nomParent(commentaire: Commentaire, liste: Commentaire[]): string {
    const parent = liste.find(item => item.id === commentaire.parentCommentaireId);
    return parent ? nomAffiche(parent.auteurId) : 'un commentaire';
  }

  chargerPublications(page = 0) {
    this.page.set(page);
    this.chargement.set(true);
    this.erreur.set('');
    this.erreurReactions.set('');
    this.reactions.set({});

    this.api.publications(page).subscribe({
      next: result => {
        this.publications.set(result.content);
        this.totalPages.set(nombrePages(result));
        this.chargement.set(false);
        this.chargerReactions(result.content);
      },
      error: error => {
        this.chargement.set(false);
        this.erreur.set(this.api.messageErreur(error));
      }
    });
  }

  publier() {
    const auteurId = this.idEtudiant();
    const contenu = this.nouveauContenu().trim();
    if (auteurId === null || !contenu || this.publicationEnCours()) return;

    this.publicationEnCours.set(true);
    this.api.creerPublication({
      auteurId,
      contenu,
      estAnonyme: this.nouvelleAnonyme(),
      categorie: this.nouvelleCategorie(),
      image: this.nouvelleImage()
    }).subscribe({
      next: () => {
        this.nouveauContenu.set('');
        this.nouvelleAnonyme.set(false);
        this.nouvelleImage.set(null);
        this.ui.toast('Votre publication a été créée.');
        this.chargerPublications(0);
      },
      error: error => {
        this.publicationEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.publicationEnCours.set(false)
    });
  }

  commencerEdition(publication: Publication) {
    this.editionId.set(publication.id);
    this.contenuEdition.set(publication.contenu);
    this.categorieEdition.set(publication.categorie);
    this.anonymeEdition.set(publication.estAnonyme);
    this.nouvelleImageEdition.set(null);
    this.supprimerImageEdition.set(false);
  }

  sauvegarderPublication(publication: Publication) {
    const contenu = this.contenuEdition().trim();
    if (!contenu || this.publicationEnCours()) return;
    this.publicationEnCours.set(true);
    this.api.modifierPublication(publication.id, {
      contenu,
      categorie: this.categorieEdition(),
      estAnonyme: this.anonymeEdition(),
      image: this.nouvelleImageEdition(),
      supprimerImage: this.supprimerImageEdition()
    }).subscribe({
      next: updated => {
        this.publications.update(items => items.map(item => item.id === updated.id ? updated : item));
        this.editionId.set(null);
        this.nouvelleImageEdition.set(null);
        this.supprimerImageEdition.set(false);
        this.ui.toast('Votre publication a été modifiée.');
      },
      error: error => {
        this.publicationEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.publicationEnCours.set(false)
    });
  }

  async supprimerPublication(publication: Publication) {
    const confirme = await this.ui.confirmer('Supprimer cette publication et tous ses commentaires ?', 'Supprimer');
    if (!confirme || this.publicationEnCours()) return;
    this.publicationEnCours.set(true);
    this.api.supprimerPublication(publication.id).subscribe({
      next: () => {
        this.publications.update(items => items.filter(item => item.id !== publication.id));
        this.ui.toast('La publication a été supprimée.');
      },
      error: error => {
        this.publicationEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.publicationEnCours.set(false)
    });
  }

  basculerCommentaires(publication: Publication) {
    if (this.commentairesOuverts() === publication.id) {
      this.commentairesOuverts.set(null);
      return;
    }
    this.commentairesOuverts.set(publication.id);
    this.erreurCommentaires.set('');
    if (!this.commentaires()[publication.id]) this.chargerCommentaires(publication.id);
  }

  chargerCommentaires(publicationId: number, recharger = false) {
    if (this.commentairesEnChargement() !== null) return;
    if (!recharger && this.commentaires()[publicationId]) return;
    this.commentairesEnChargement.set(publicationId);
    this.erreurCommentaires.set('');
    this.api.commentaires(publicationId).subscribe({
      next: result => this.commentaires.update(all => ({ ...all, [publicationId]: result.content })),
      error: error => {
        this.erreurCommentaires.set(this.api.messageErreur(error));
        this.commentairesEnChargement.set(null);
      },
      complete: () => this.commentairesEnChargement.set(null)
    });
  }

  brouillonCommentaire(publicationId: number): string {
    return this.commentairesBrouillons()[publicationId] ?? '';
  }

  definirBrouillonCommentaire(publicationId: number, contenu: string) {
    this.commentairesBrouillons.update(all => ({ ...all, [publicationId]: contenu }));
  }

  brouillonReponse(commentaireId: number): string {
    return this.reponsesBrouillons()[commentaireId] ?? '';
  }

  definirBrouillonReponse(commentaireId: number, contenu: string) {
    this.reponsesBrouillons.update(all => ({ ...all, [commentaireId]: contenu }));
  }

  envoyerCommentaire(publicationId: number, parentCommentaireId?: number) {
    const auteurId = this.idEtudiant();
    const contenu = parentCommentaireId === undefined
      ? this.brouillonCommentaire(publicationId).trim()
      : this.brouillonReponse(parentCommentaireId).trim();
    if (auteurId === null || !contenu || this.commentaireEnCours()) return;

    this.commentaireEnCours.set(true);
    const request: CreateCommentRequest = {
      auteurId,
      contenu,
      ...(parentCommentaireId === undefined ? {} : { parentCommentaireId })
    };
    this.api.creerCommentaire(publicationId, request).subscribe({
      next: () => {
        this.definirBrouillonCommentaire(publicationId, '');
        if (parentCommentaireId !== undefined) {
          this.definirBrouillonReponse(parentCommentaireId, '');
          this.repondreA.set(null);
        }
        this.chargerCommentaires(publicationId, true);
        this.ui.toast('Votre commentaire a été ajouté.');
      },
      error: error => {
        this.commentaireEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.commentaireEnCours.set(false)
    });
  }

  commencerEditionCommentaire(commentaire: Commentaire) {
    this.commentaireEditionId.set(commentaire.id);
    this.contenuCommentaireEdition.set(commentaire.contenu);
  }

  sauvegarderCommentaire(publicationId: number, commentaire: Commentaire) {
    const contenu = this.contenuCommentaireEdition().trim();
    if (!contenu || this.commentaireEnCours()) return;
    this.commentaireEnCours.set(true);
    this.api.modifierCommentaire(publicationId, commentaire.id, contenu).subscribe({
      next: () => {
        this.commentaireEditionId.set(null);
        this.chargerCommentaires(publicationId, true);
        this.ui.toast('Votre commentaire a été modifié.');
      },
      error: error => {
        this.commentaireEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.commentaireEnCours.set(false)
    });
  }

  async supprimerCommentaire(publicationId: number, commentaire: Commentaire) {
    const confirme = await this.ui.confirmer('Supprimer ce commentaire et ses réponses ?', 'Supprimer');
    if (!confirme || this.commentaireEnCours()) return;
    this.commentaireEnCours.set(true);
    this.api.supprimerCommentaire(publicationId, commentaire.id).subscribe({
      next: () => {
        this.chargerCommentaires(publicationId, true);
        this.ui.toast('Le commentaire et ses réponses ont été supprimés.');
      },
      error: error => {
        this.commentaireEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.commentaireEnCours.set(false)
    });
  }

  reagir(publication: Publication, type: TypeReaction) {
    const utilisateurId = this.idEtudiant();
    const actuel = this.reactions()[publication.id];
    if (utilisateurId === null || !actuel || this.reactionEnCours() !== null) return;

    this.reactionEnCours.set(publication.id);
    const operation: Observable<ResultatOperationReaction> = !actuel.mienne
      ? this.api.creerReaction(publication.id, utilisateurId, type).pipe(
        map((reaction): ResultatOperationReaction => ({ reaction, supprimee: false }))
      )
      : actuel.mienne.type === type
        ? this.api.supprimerReaction(publication.id, utilisateurId).pipe(
          map((): ResultatOperationReaction => ({ reaction: null, supprimee: true }))
        )
        : this.api.modifierReaction(publication.id, utilisateurId, type).pipe(
          map((reaction): ResultatOperationReaction => ({ reaction, supprimee: false }))
        );

    operation.subscribe({
      next: result => this.reactions.update(all => ({
        ...all,
        [publication.id]: {
          total: Math.max(0, actuel.total + (!actuel.mienne ? 1 : result.supprimee ? -1 : 0)),
          mienne: result.reaction
        }
      })),
      error: error => {
        this.reactionEnCours.set(null);
        this.ui.toast(this.api.messageErreur(error), 'ko');
        if (error?.status === 409) this.chargerReactions([publication]);
      },
      complete: () => this.reactionEnCours.set(null)
    });
  }

  ouvrirSignalement(type: TypeCibleSignalement, id: number) {
    const cible = this.cibleSignalement();
    if (cible?.type === type && cible.id === id) {
      this.annulerSignalement();
      return;
    }
    this.cibleSignalement.set({ type, id });
    this.motifSignalement.set('');
  }

  signalementOuvert(type: TypeCibleSignalement, id: number): boolean {
    const cible = this.cibleSignalement();
    return cible?.type === type && cible.id === id;
  }

  envoyerSignalement() {
    const auteurId = this.idEtudiant();
    const cible = this.cibleSignalement();
    const motif = this.motifSignalement().trim();
    if (!cible || auteurId === null || !motif || this.signalementEnCours()) return;

    this.signalementEnCours.set(true);
    this.api.signaler({
      auteurId,
      motif,
      ...(cible.type === 'PUBLICATION' ? { publicationId: cible.id } : { commentaireId: cible.id })
    }).subscribe({
      next: () => {
        this.annulerSignalement();
        this.ui.toast('Merci. Votre signalement a été transmis à la modération.');
      },
      error: error => {
        this.signalementEnCours.set(false);
        this.ui.toast(this.api.messageErreur(error), 'ko');
      },
      complete: () => this.signalementEnCours.set(false)
    });
  }

  annulerSignalement() {
    this.cibleSignalement.set(null);
    this.motifSignalement.set('');
  }

  private chargerReactions(publications: Publication[]) {
    if (!publications.length) return;
    const utilisateurId = this.idEtudiant();
    const appels = publications.map(publication =>
      this.api.reactions(publication.id).pipe(
        map((resultat: PageReponse<Reaction>): ResultatReactions => ({
          publicationId: publication.id,
          etat: {
            total: resultat.page?.totalElements ?? resultat.totalElements ?? resultat.content.length,
            mienne: resultat.content.find(reaction => reaction.utilisateurId === utilisateurId) ?? null
          }
        })),
        catchError(error => {
          this.erreurReactions.set(this.api.messageErreur(error));
          return of({ publicationId: publication.id, etat: null });
        })
      )
    );

    forkJoin(appels).subscribe(resultats => {
      const etats: Record<number, EtatReactions> = {};
      resultats.forEach(resultat => {
        if (resultat.etat) etats[resultat.publicationId] = resultat.etat;
      });
      this.reactions.set(etats);
    });
  }
}
