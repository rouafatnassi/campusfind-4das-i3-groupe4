import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { StudyCommunityApi } from '../study-community.api';
import { Adhesion, GroupeVue, Matiere, MembreProfil, Message, Mode, Participation, SalleCampus, SeanceVue } from '../study-community.models';
import { Ui } from '../../../core/ui';
import { Modal } from '../../../components/modal';
import { Badge } from '../components/badge';
import { Avatar } from '../../../components/avatar';
import { SeanceCard } from '../components/seance-card';
import { dansJours, dateLongue, estPasse, heure, nomAffiche, versJava } from '../../../core/format';

type Onglet = 'discussion' | 'seances' | 'membres';

@Component({
  selector: 'app-groupe',
  imports: [FormsModule, RouterLink, Modal, Badge, Avatar, SeanceCard],
  styleUrl: '../study-community.scss',
  template: `
    <a routerLink="/app/communaute/groupes" class="retour">← Groupes d'étude</a>

    @if (vue(); as v) {
      <!-- ===================== EN-TETE DU GROUPE ===================== -->
      <section class="carte entete-groupe">
        <div class="entete-groupe-gauche">
          <div class="groupe-haut">
            <span class="etiquette">{{ matiere()?.code ?? '…' }}</span>
            <app-badge [valeur]="v.groupe.visibilite" />
            <app-badge [valeur]="v.groupe.statut" />
            @if (complet()) { <span class="badge rouge">Complet</span> }
          </div>
          <h1>{{ v.groupe.nom }}</h1>
          <p class="muet">{{ v.groupe.description || 'Pas de description.' }}</p>
          <p class="meta">
            {{ matiere()?.nom }} · créé par <b>{{ nom(v.groupe.createurId) }}</b> le {{ v.groupe.creeLe.slice(0, 10) }}
            @if (v.groupe.modifieLe) { · modifié le {{ v.groupe.modifieLe.slice(0, 10) }} }
          </p>
          <div class="jauge-ligne">
            <div class="jauge"><span [style.width.%]="100 * v.membresActifs / v.groupe.capaciteMax"></span></div>
            <small>{{ v.membresActifs }}/{{ v.groupe.capaciteMax }} membres</small>
          </div>
        </div>

        <div class="entete-groupe-actions">
          @if (estMembre()) {
            <app-badge [valeur]="v.monRole" />
          } @else if (v.monStatut) {
            <app-badge [valeur]="v.monStatut" />
          }
          @if (!estMembre() && v.groupe.statut === 'ACTIF' && v.monStatut !== 'EN_ATTENTE' && v.monStatut !== 'EXCLUE' && !complet()) {
            <button (click)="rejoindre()">{{ v.groupe.visibilite === 'PRIVE' ? 'Demander à rejoindre' : 'Rejoindre le groupe' }}</button>
          }
          @if (estMembre() && v.monRole !== 'PROPRIETAIRE') {
            <button class="sec" (click)="quitter()">Quitter le groupe</button>
          }
          @if (proprietaire()) {
            <div class="boutons-ligne">
              @if (v.groupe.statut === 'ACTIF') {
                <button class="sec" (click)="ouvrirEditionGroupe()">Modifier</button>
                <button class="sec" (click)="archiver()">Archiver</button>
              }
              <button class="danger" (click)="supprimerGroupe()">Supprimer</button>
            </div>
          }
        </div>
      </section>

      @if (!estMembre()) {
        <div class="carte vide">
          @if (v.monStatut === 'EN_ATTENTE') {
            Votre demande est en attente de validation par un responsable du groupe.
          } @else if (v.monStatut === 'EXCLUE') {
            Vous avez été exclu(e) de ce groupe.
          } @else {
            Rejoignez le groupe pour voir la discussion, les séances et les membres.
          }
        </div>
      } @else {
        <!-- ===================== ONGLETS ===================== -->
        <div class="onglets">
          <button [class.on]="onglet() === 'discussion'" (click)="onglet.set('discussion')">Discussion <span class="compteur">{{ messages().length }}</span></button>
          <button [class.on]="onglet() === 'seances'" (click)="onglet.set('seances')">Séances <span class="compteur">{{ seances().length }}</span></button>
          <button [class.on]="onglet() === 'membres'" (click)="onglet.set('membres')">Membres <span class="compteur">{{ actifs().length }}</span>
            @if (enAttente().length && responsable()) { <span class="pastille">{{ enAttente().length }}</span> }
          </button>
        </div>

        <!-- ===================== DISCUSSION (MessageGroupe) ===================== -->
        @if (onglet() === 'discussion') {
          <section class="carte discussion">
            <div class="fil">
              @for (m of messages(); track m.id) {
                <div class="bulle-ligne" [class.moi]="m.auteurId === api.etudiant()">
                  <app-avatar [id]="m.auteurId" [taille]="30" />
                  <div class="bulle">
                    <div class="bulle-entete">
                      <b>{{ nom(m.auteurId) }}</b> <small class="muet">{{ dateLongue(m.envoyeLe) }}@if (m.modifieLe) { · modifié }</small>
                    </div>
                    @if (messageEdite() === m.id) {
                      <textarea [(ngModel)]="texteEdition" rows="2"></textarea>
                      <div class="boutons-ligne">
                        <button class="petit" (click)="enregistrerMessage(m)">Enregistrer</button>
                        <button class="sec petit" (click)="messageEdite.set(null)">Annuler</button>
                      </div>
                    } @else {
                      <p>{{ m.contenu }}</p>
                      <div class="bulle-actions">
                        @if (m.auteurId === api.etudiant()) { <button class="lien" (click)="editerMessage(m)">Modifier</button> }
                        @if (m.auteurId === api.etudiant() || responsable()) {
                          <button class="lien rouge" (click)="supprimerMessage(m)">Supprimer</button>
                        }
                      </div>
                    }
                  </div>
                </div>
              } @empty { <p class="vide">Aucun message. Lancez la discussion !</p> }
            </div>
            @if (vue()?.groupe?.statut === 'ACTIF') {
              <form class="saisie" (ngSubmit)="envoyer()">
                <input name="contenu" [(ngModel)]="nouveauMessage" placeholder="Écrire un message au groupe…" maxlength="4000" autocomplete="off">
                <button type="submit" [disabled]="!nouveauMessage.trim()">Envoyer</button>
              </form>
            }
          </section>
        }

        <!-- ===================== SEANCES (SeanceRevision) ===================== -->
        @if (onglet() === 'seances') {
          <div class="entete-section">
            <h2>Séances de révision</h2>
            @if (vue()?.groupe?.statut === 'ACTIF') { <button (click)="nouvelleSeance()">+ Planifier une séance</button> }
          </div>
          @for (sv of seances(); track sv.seance.id) {
            <app-seance-card [sv]="sv"
                             (inscrire)="faire(api.inscrire(sv.seance.id), 'Inscription enregistrée')"
                             (desinscrire)="faire(api.desinscrire(sv.seance.id), 'Désinscription enregistrée')"
                             (details)="ouvrirSeance(sv)" />
          } @empty { <div class="carte vide">Aucune séance planifiée.</div> }
        }

        <!-- ===================== MEMBRES (AdhesionGroupe) ===================== -->
        @if (onglet() === 'membres') {
          @if (responsable() && enAttente().length) {
            <section class="carte">
              <h2>Demandes en attente</h2>
              @for (a of enAttente(); track a.id) {
                <div class="membre">
                  <app-avatar [id]="a.etudiantId" />
                  <div class="membre-info"><b>{{ nom(a.etudiantId) }}</b><small class="muet">demande du {{ dateLongue(a.demandeLe) }}</small></div>
                  <button class="petit" (click)="faire(api.decider(gid(), a.id, true), 'Demande acceptée')">Accepter</button>
                  <button class="sec petit" (click)="faire(api.decider(gid(), a.id, false), 'Demande refusée')">Refuser</button>
                </div>
              }
            </section>
          }

          <section class="carte">
            <h2>Membres</h2>
            @for (a of actifs(); track a.id) {
              <div class="membre">
                <app-avatar [id]="a.etudiantId" />
                <div class="membre-info">
                  <b>{{ nom(a.etudiantId) }} @if (a.etudiantId === api.etudiant()) { <small class="muet">(vous)</small> }</b>
                  <small class="muet">membre depuis le {{ (a.valideeLe ?? a.demandeLe).slice(0, 10) }}</small>
                </div>
                <app-badge [valeur]="a.role" />
                <button class="sec petit" (click)="voirProfil(a)" title="Profil récupéré chez User Management (OpenFeign)">Profil</button>
                @if (proprietaire() && a.role !== 'PROPRIETAIRE') {
                  <button class="sec petit" (click)="changerRole(a)">{{ a.role === 'MEMBRE' ? 'Nommer modérateur' : 'Retirer modérateur' }}</button>
                  <button class="sec petit" (click)="transferer(a)">Transférer la propriété</button>
                }
                @if (peutExclure(a)) { <button class="danger petit" (click)="exclure(a)">Exclure</button> }
              </div>
            }
          </section>

          @if (anciens().length) {
            <section class="carte">
              <h2>Historique des adhésions</h2>
              @for (a of anciens(); track a.id) {
                <div class="membre attenue">
                  <app-avatar [id]="a.etudiantId" [taille]="28" />
                  <div class="membre-info"><b>{{ nom(a.etudiantId) }}</b>
                    <small class="muet">@if (a.sortieLe) { le {{ a.sortieLe.slice(0, 10) }} }</small></div>
                  <app-badge [valeur]="a.statut" />
                </div>
              }
            </section>
          }
        }
      }

      <!-- ===================== MODALES ===================== -->
      <app-modal [ouvert]="editionGroupe()" titre="Modifier le groupe" (fermer)="editionGroupe.set(false)">
        <form (ngSubmit)="modifierGroupe()" #fg="ngForm">
          <label class="champ">Nom <input name="nom" [(ngModel)]="formGroupe.nom" required maxlength="140"></label>
          <label class="champ">Description <textarea name="desc" [(ngModel)]="formGroupe.description" rows="3"></textarea></label>
          <div class="deux">
            <label class="champ">Capacité maximale <input name="cap" type="number" [(ngModel)]="formGroupe.capaciteMax" min="2" max="200" required></label>
            <label class="champ">Visibilité
              <select name="vis" [(ngModel)]="formGroupe.visibilite"><option value="PUBLIC">Public</option><option value="PRIVE">Privé</option></select>
            </label>
          </div>
          <div class="boutons">
            <button type="button" class="sec" (click)="editionGroupe.set(false)">Annuler</button>
            <button type="submit" [disabled]="fg.invalid">Enregistrer</button>
          </div>
        </form>
      </app-modal>

      <app-modal [ouvert]="formSeanceOuvert()" [titre]="seanceEditee() ? 'Modifier la séance' : 'Planifier une séance'" (fermer)="formSeanceOuvert.set(false)">
        <form (ngSubmit)="enregistrerSeance()" #fs="ngForm">
          <label class="champ">Titre <input name="titre" [(ngModel)]="formSeance.titre" required maxlength="160"></label>
          <label class="champ">Description <textarea name="desc" [(ngModel)]="formSeance.description" rows="2"></textarea></label>
          <div class="deux">
            <label class="champ">Début <input name="debut" type="datetime-local" [(ngModel)]="formSeance.debut" required></label>
            <label class="champ">Fin <input name="fin" type="datetime-local" [(ngModel)]="formSeance.fin" required></label>
          </div>
          <div class="deux">
            <label class="champ">Mode
              <select name="mode" [(ngModel)]="formSeance.mode" [disabled]="!!seanceEditee()">
                <option value="EN_LIGNE">En ligne</option><option value="PRESENTIEL">Présentiel</option><option value="HYBRIDE">Hybride</option>
              </select>
            </label>
            <label class="champ">Places <input name="cap" type="number" [(ngModel)]="formSeance.capaciteMax" min="1" max="200" required></label>
          </div>
          @if (formSeance.mode !== 'EN_LIGNE') {
            <label class="champ">Salle (réservée auprès de Room Reservation via OpenFeign)
              @if (salles().length) {
                <select name="espace" [(ngModel)]="formSeance.espaceId" [disabled]="!!seanceEditee()" required>
                  <option [ngValue]="null" disabled>Choisir une salle…</option>
                  @for (sa of salles(); track sa.id) {
                    <option [ngValue]="sa.id" [disabled]="sa.status !== 'ACTIVE'">
                      {{ sa.name }} · {{ sa.capacity }} places{{ sa.status !== 'ACTIVE' ? ' (indisponible)' : '' }}
                    </option>
                  }
                </select>
              } @else {
                <input name="espace" type="number" [(ngModel)]="formSeance.espaceId" [disabled]="!!seanceEditee()" placeholder="Numéro de la salle" min="1" required>
              }
            </label>
          }
          @if (formSeance.mode !== 'PRESENTIEL') {
            <label class="champ">Lien de visioconférence <input name="lien" [(ngModel)]="formSeance.lienVisio" placeholder="https://…" required></label>
          }
          @if (seanceEditee() && formSeance.mode !== 'EN_LIGNE') {
            <p class="aide">Pour une séance sur campus, l'horaire ne peut pas changer : la salle est réservée pour ce créneau.</p>
          }
          <div class="boutons">
            <button type="button" class="sec" (click)="formSeanceOuvert.set(false)">Annuler</button>
            <button type="submit" [disabled]="fs.invalid">{{ seanceEditee() ? 'Enregistrer' : 'Planifier' }}</button>
          </div>
        </form>
      </app-modal>

      <app-modal [ouvert]="!!seanceOuverte()" [titre]="seanceOuverte()?.seance?.titre ?? ''" [large]="true" (fermer)="seanceOuverte.set(null)">
        @if (seanceOuverte(); as sv) {
          <div class="groupe-haut">
            <app-badge [valeur]="sv.seance.statut" /> <app-badge [valeur]="sv.seance.mode" />
            @if (sv.maParticipation) { <app-badge [valeur]="sv.maParticipation" /> }
          </div>
          <p>{{ dateLongue(sv.seance.debut) }} → {{ heure(sv.seance.fin) }} · organisée par <b>{{ nom(sv.seance.organisateurId) }}</b></p>
          @if (sv.seance.description) { <p class="muet">{{ sv.seance.description }}</p> }
          <p class="meta">
            @if (sv.seance.espaceId) { Salle {{ sv.seance.espaceId }} · réservation {{ sv.seance.reservationId ?? 'en attente' }} · }
            @if (sv.seance.lienVisio) { <a [href]="sv.seance.lienVisio" target="_blank" rel="noopener">{{ sv.seance.lienVisio }}</a> · }
            {{ sv.inscrits }}/{{ sv.seance.capaciteMax }} inscrits
          </p>

          @if (gere(sv)) {
            <div class="boutons-ligne">
              @if (sv.seance.statut !== 'CANCELLED' && sv.seance.statut !== 'COMPLETED') {
                <button class="sec petit" (click)="editerSeance(sv)">Modifier</button>
                <button class="sec petit" (click)="annulerSeance(sv)">Annuler la séance</button>
              }
              @if (sv.seance.statut === 'CONFIRMED') {
                <button class="sec petit" (click)="faire(api.terminerSeance(sv.seance.id), 'Séance terminée')">Marquer terminée</button>
              }
              <button class="danger petit" (click)="supprimerSeance(sv)">Supprimer</button>
            </div>
          }

          <h3>Participants</h3>
          @for (p of participants(); track p.id) {
            <div class="membre">
              <app-avatar [id]="p.etudiantId" [taille]="28" />
              <div class="membre-info"><b>{{ nom(p.etudiantId) }}</b><small class="muet">inscrit le {{ p.inscritLe.slice(0, 10) }}</small></div>
              <app-badge [valeur]="p.statut" />
              @if (gere(sv) && p.statut !== 'ANNULE' && (sv.seance.statut === 'CONFIRMED' || sv.seance.statut === 'COMPLETED')) {
                <button class="sec petit" [class.actif]="p.statut === 'PRESENT'" (click)="presence(sv, p, 'PRESENT')">Présent</button>
                <button class="sec petit" [class.actif]="p.statut === 'ABSENT'" (click)="presence(sv, p, 'ABSENT')">Absent</button>
              }
            </div>
          } @empty { <p class="muet">Aucun participant.</p> }
        }
      </app-modal>

      <app-modal [ouvert]="!!profil()" titre="Profil de l'étudiant" (fermer)="profil.set(null)">
        @if (profil(); as p) {
          <div class="membre">
            <app-avatar [id]="p.adhesion.etudiantId" [taille]="48" />
            <div class="membre-info"><b>{{ p.profil.nom }}</b><small class="muet">identifiant : {{ p.profil.id }}</small></div>
            <app-badge [valeur]="p.adhesion.role" />
          </div>
          <p class="aide">Ces informations viennent du microservice User Management (appel OpenFeign
            <code>GET /api/users/{{ p.profil.id }}</code>).</p>
        }
      </app-modal>
    } @else {
      <div class="carte vide">Chargement du groupe…</div>
    }
  `
})
export class GroupePage {
  api = inject(StudyCommunityApi);
  private ui = inject(Ui);
  private router = inject(Router);
  nom = nomAffiche; dateLongue = dateLongue; heure = heure;

  id = input.required<string>();
  gid = computed(() => Number(this.id()));

  vue = signal<GroupeVue | null>(null);
  matiere = signal<Matiere | null>(null);
  membres = signal<Adhesion[]>([]);
  messages = signal<Message[]>([]);
  salles = signal<SalleCampus[]>([]);
  seances = signal<SeanceVue[]>([]);
  participants = signal<Participation[]>([]);
  profil = signal<MembreProfil | null>(null);
  onglet = signal<Onglet>('discussion');

  editionGroupe = signal(false);
  formSeanceOuvert = signal(false);
  seanceEditee = signal<number | null>(null);
  seanceOuverte = signal<SeanceVue | null>(null);
  messageEdite = signal<number | null>(null);

  formGroupe = { nom: '', description: '', capaciteMax: 10, visibilite: 'PUBLIC' };
  formSeance = this.seanceVide();
  nouveauMessage = '';
  texteEdition = '';

  actifs = computed(() => this.membres().filter(a => a.statut === 'ACTIVE')
      .sort((a, b) => this.rang(a.role) - this.rang(b.role)));
  enAttente = computed(() => this.membres().filter(a => a.statut === 'EN_ATTENTE'));
  anciens = computed(() => this.membres().filter(a => !['ACTIVE', 'EN_ATTENTE'].includes(a.statut)));
  complet = computed(() => { const v = this.vue(); return !!v && v.membresActifs >= v.groupe.capaciteMax; });

  constructor() {
    effect(() => { this.gid(); this.api.etudiant(); this.charger(); });
  }

  private rang(r: string) { return r === 'PROPRIETAIRE' ? 0 : r === 'MODERATEUR' ? 1 : 2; }
  estMembre() { return this.vue()?.monStatut === 'ACTIVE'; }
  proprietaire() { return this.estMembre() && this.vue()?.monRole === 'PROPRIETAIRE'; }
  responsable() { const r = this.vue()?.monRole; return this.estMembre() && (r === 'PROPRIETAIRE' || r === 'MODERATEUR'); }
  gere(sv: SeanceVue) { return sv.seance.organisateurId === this.api.etudiant() || this.responsable(); }
  peutExclure(a: Adhesion) {
    const moi = this.vue()?.monRole;
    if (a.role === 'PROPRIETAIRE' || a.etudiantId === this.api.etudiant()) return false;
    return moi === 'PROPRIETAIRE' || (moi === 'MODERATEUR' && a.role === 'MEMBRE');
  }

  // ---------------------------------------------------------------- chargement
  charger() {
    this.api.groupe(this.gid()).subscribe({
      next: v => {
        this.vue.set(v);
        this.api.matieres().subscribe({ next: l => this.matiere.set(l.find(m => m.id === v.groupe.matiereId) ?? null), error: () => {} });
        if (v.monStatut === 'ACTIVE') {
          this.api.membres(this.gid()).subscribe({ next: l => this.membres.set(l), error: () => {} });
          this.api.messages(this.gid()).subscribe({ next: l => this.messages.set(l), error: () => {} });
          this.api.seances(this.gid()).subscribe({
            next: l => {
              this.seances.set(l);
              const ouverte = this.seanceOuverte();
              if (ouverte) this.ouvrirSeance(l.find(x => x.seance.id === ouverte.seance.id) ?? null);
            },
            error: () => {}
          });
        } else {
          this.membres.set([]); this.messages.set([]); this.seances.set([]);
        }
      },
      error: () => this.vue.set(null)
    });
  }

  /** Execute une action, affiche un message de succes et recharge le groupe. */
  faire(action: Observable<unknown>, succes: string, apres?: () => void) {
    action.subscribe({ next: () => { this.ui.toast(succes); apres?.(); this.charger(); }, error: () => {} });
  }

  // ---------------------------------------------------------------- groupe
  rejoindre() {
    this.api.rejoindre(this.gid()).subscribe({
      next: a => { this.ui.toast(a.statut === 'ACTIVE' ? 'Bienvenue dans le groupe !' : 'Demande envoyée'); this.charger(); },
      error: () => {}
    });
  }
  async quitter() {
    if (await this.ui.confirmer('Quitter ce groupe ?', 'Quitter')) this.faire(this.api.quitter(this.gid()), 'Vous avez quitté le groupe');
  }
  ouvrirEditionGroupe() {
    const g = this.vue()!.groupe;
    this.formGroupe = { nom: g.nom, description: g.description ?? '', capaciteMax: g.capaciteMax, visibilite: g.visibilite };
    this.editionGroupe.set(true);
  }
  modifierGroupe() { this.faire(this.api.modifierGroupe(this.gid(), this.formGroupe), 'Groupe modifié', () => this.editionGroupe.set(false)); }
  async archiver() {
    if (await this.ui.confirmer('Archiver ce groupe ? Il ne sera plus possible d’y écrire ni d’y planifier de séance.', 'Archiver')) {
      this.faire(this.api.archiverGroupe(this.gid()), 'Groupe archivé');
    }
  }
  async supprimerGroupe() {
    if (!(await this.ui.confirmer('Supprimer définitivement ce groupe, ses messages, séances et adhésions ?', 'Supprimer'))) return;
    this.api.supprimerGroupe(this.gid()).subscribe({
      next: () => { this.ui.toast('Groupe supprimé'); this.router.navigate(['/app/communaute/groupes']); }, error: () => {}
    });
  }

  // ---------------------------------------------------------------- membres
  voirProfil(a: Adhesion) { this.api.profil(this.gid(), a.id).subscribe({ next: p => this.profil.set(p), error: () => {} }); }
  changerRole(a: Adhesion) {
    const role = a.role === 'MEMBRE' ? 'MODERATEUR' : 'MEMBRE';
    this.faire(this.api.changerRole(this.gid(), a.id, role), `${nomAffiche(a.etudiantId)} est maintenant ${role === 'MODERATEUR' ? 'modérateur' : 'membre'}`);
  }
  async transferer(a: Adhesion) {
    if (await this.ui.confirmer(`Transférer la propriété à ${nomAffiche(a.etudiantId)} ? Vous deviendrez modérateur.`, 'Transférer')) {
      this.faire(this.api.transferer(this.gid(), a.id), 'Propriété transférée');
    }
  }
  async exclure(a: Adhesion) {
    if (await this.ui.confirmer(`Exclure ${nomAffiche(a.etudiantId)} du groupe ?`, 'Exclure')) {
      this.faire(this.api.exclure(this.gid(), a.id), 'Membre exclu');
    }
  }

  // ---------------------------------------------------------------- messages
  envoyer() {
    const texte = this.nouveauMessage.trim();
    if (!texte) return;
    this.api.envoyer(this.gid(), texte).subscribe({ next: () => { this.nouveauMessage = ''; this.charger(); }, error: () => {} });
  }
  editerMessage(m: Message) { this.texteEdition = m.contenu; this.messageEdite.set(m.id); }
  enregistrerMessage(m: Message) {
    this.faire(this.api.modifierMessage(m.id, this.texteEdition), 'Message modifié', () => this.messageEdite.set(null));
  }
  async supprimerMessage(m: Message) {
    if (await this.ui.confirmer('Supprimer ce message ?', 'Supprimer')) this.faire(this.api.supprimerMessage(m.id), 'Message supprimé');
  }

  // ---------------------------------------------------------------- seances
  seanceVide() {
    return { titre: '', description: '', debut: dansJours(2, 14), fin: dansJours(2, 16), mode: 'EN_LIGNE' as Mode,
      espaceId: null as number | null, lienVisio: 'https://meet.google.com/', capaciteMax: 8 };
  }
  nouvelleSeance() {
    this.seanceEditee.set(null);
    this.formSeance = this.seanceVide();
    this.formSeanceOuvert.set(true);
    // Liste des salles de Room Reservation (si MS2 ne repond pas : saisie du numero)
    this.api.salles().subscribe({ next: l => this.salles.set(l), error: () => this.salles.set([]) });
  }
  editerSeance(sv: SeanceVue) {
    const s = sv.seance;
    this.seanceEditee.set(s.id);
    this.formSeance = { titre: s.titre, description: s.description ?? '', debut: s.debut.slice(0, 16), fin: s.fin.slice(0, 16),
      mode: s.mode, espaceId: s.espaceId, lienVisio: s.lienVisio ?? '', capaciteMax: s.capaciteMax };
    this.seanceOuverte.set(null);
    this.formSeanceOuvert.set(true);
  }
  enregistrerSeance() {
    const f = this.formSeance;
    const id = this.seanceEditee();
    const commun = { titre: f.titre, description: f.description, debut: versJava(f.debut), fin: versJava(f.fin),
      lienVisio: f.mode === 'PRESENTIEL' ? null : f.lienVisio, capaciteMax: f.capaciteMax };
    const req = id
        ? this.api.modifierSeance(id, commun)
        : this.api.creerSeance({ ...commun, groupeId: this.gid(), mode: f.mode, espaceId: f.mode === 'EN_LIGNE' ? null : f.espaceId });
    this.faire(req, id ? 'Séance modifiée' : 'Séance planifiée', () => this.formSeanceOuvert.set(false));
  }
  ouvrirSeance(sv: SeanceVue | null) {
    this.seanceOuverte.set(sv);
    if (sv) this.api.participants(sv.seance.id).subscribe({ next: l => this.participants.set(l), error: () => {} });
  }
  async annulerSeance(sv: SeanceVue) {
    if (await this.ui.confirmer('Annuler cette séance ? Les inscrits seront notifiés.', 'Annuler la séance')) {
      this.faire(this.api.annulerSeance(sv.seance.id), 'Séance annulée');
    }
  }
  async supprimerSeance(sv: SeanceVue) {
    if (!(await this.ui.confirmer('Supprimer définitivement cette séance ?', 'Supprimer'))) return;
    this.faire(this.api.supprimerSeance(sv.seance.id), 'Séance supprimée', () => this.seanceOuverte.set(null));
  }
  presence(sv: SeanceVue, p: Participation, statut: 'PRESENT' | 'ABSENT') {
    this.faire(this.api.presence(sv.seance.id, p.id, statut), `${nomAffiche(p.etudiantId)} : ${statut === 'PRESENT' ? 'présent(e)' : 'absent(e)'}`);
  }
  passee = estPasse;
}