import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  CommunityApi, errorText, GroupMessage, GroupView, Membership,
  Mode, SessionCreate, SessionView, Subject, Visibility
} from '../core/community-api';

@Component({
  standalone: true,
  imports: [RouterLink, FormsModule],
  template: `
    <div class="breadcrumbs"><a routerLink="/groupes">Groupes d'étude</a><span>›</span><span>{{group?.groupe?.nom || 'Détails'}}</span></div>
    @if (error) { <div class="alert alert-error">{{error}} <button class="inline-button" (click)="load()">Réessayer</button></div> }
    @if (loading) { <div class="surface-card page-loading">Chargement de la communauté…</div> }
    @if (group; as item) {
      <section class="group-hero">
        <div class="group-hero-icon">✳</div>
        <div class="group-hero-body"><div class="group-hero-badges"><span class="pill pill-light">{{item.groupe.visibilite === 'PUBLIC' ? '◉ Groupe public' : '⌁ Groupe privé'}}</span><span class="pill pill-light">{{subjectName(item.groupe.matiereId)}}</span></div>
          <h1>{{item.groupe.nom}}</h1><p>{{item.groupe.description || 'Grandir ensemble, un apprentissage à la fois.'}}</p>
          <div class="group-hero-meta"><span>◌ {{item.membresActifs}} / {{item.groupe.capaciteMax}} membres</span><span>✦ Créé par {{item.groupe.createurId}}</span></div>
        </div>
        <div class="group-hero-actions">
          @if (item.monStatut === 'ACTIVE') {
            <span class="member-confirmation">✓ Tu es membre de ce groupe</span>
            @if (item.monRole !== 'PROPRIETAIRE') {<button class="btn btn-outline-light" (click)="leave()">Quitter le groupe</button>}
          } @else if (item.monStatut === 'EN_ATTENTE') {
            <span class="member-confirmation">◷ Demande en attente</span>
          } @else { <button class="btn btn-white" (click)="join()">+ {{item.groupe.visibilite === 'PUBLIC' ? 'Rejoindre le groupe' : 'Demander à rejoindre'}}</button> }
        </div>
      </section>

      @if (notice) { <div class="alert alert-success">✓ {{notice}}</div> }

      @if (isMember) {
        <div class="detail-layout">
          <div class="detail-main">
            <div class="tabs" role="tablist" aria-label="Informations du groupe">
              <button role="tab" type="button" [attr.aria-selected]="tab === 'chat'" [class.tab-active]="tab === 'chat'" (click)="tab = 'chat'">◎ Discussions <span>{{messages.length}}</span></button>
              <button role="tab" type="button" [attr.aria-selected]="tab === 'sessions'" [class.tab-active]="tab === 'sessions'" (click)="tab = 'sessions'">▤ Séances <span>{{sessions.length}}</span></button>
              <button role="tab" type="button" [attr.aria-selected]="tab === 'members'" [class.tab-active]="tab === 'members'" (click)="tab = 'members'">◌ Membres <span>{{members.length}}</span></button>
            </div>

            @if (tab === 'chat') {
              <section class="surface-card detail-panel discussion-panel">
                <div class="section-head"><div><span class="section-kicker">ÉCHANGEONS NOS IDÉES</span><h2>Discussions du groupe</h2></div><span class="live-badge"><span class="status-dot"></span> Espace de discussion</span></div>
                <div class="chat-messages">
                  @for (m of messages; track m.id) {
                    <div class="chat-item" [class.chat-own]="m.auteurId === api.actor()">
                      <div class="avatar" [class.avatar-mine]="m.auteurId === api.actor()">{{ avatar(m.auteurId) }}</div>
                      <div class="chat-bubble-wrap"><div class="chat-author"><b>{{m.auteurId === api.actor() ? 'Toi' : m.auteurId}}</b><time>{{dateTime(m.envoyeLe)}}</time></div>
                        @if (editingMessage === m.id) {
                          <textarea [(ngModel)]="editContent" rows="2" maxlength="4000"></textarea><div class="message-edit-actions"><button class="btn btn-small btn-primary" (click)="saveMessage(m.id)">Enregistrer</button><button class="btn btn-small btn-ghost" (click)="editingMessage = null">Annuler</button></div>
                        } @else {
                          <div class="chat-bubble">{{m.contenu}}</div>
                          @if (m.auteurId === api.actor()) { <div class="message-actions"><button (click)="editingMessage = m.id; editContent = m.contenu">Modifier</button><button (click)="deleteMessage(m.id)">Supprimer</button></div> }
                        }
                      </div>
                    </div>
                  } @empty { <div class="empty-small"><div class="empty-small-icon">✳</div><b>La discussion commence ici !</b><p>Envoie le premier message et lance la conversation.</p></div> }
                </div>
                <div class="chat-composer"><div class="avatar avatar-teal">{{avatar(api.actor())}}</div><input [(ngModel)]="newMessage" maxlength="4000" placeholder="Partage une idée avec ton groupe…" (keyup.enter)="sendMessage()" aria-label="Nouveau message"><button class="send-button" type="button" (click)="sendMessage()" [disabled]="busy || !newMessage.trim()" aria-label="Envoyer">➤</button></div>
              </section>
            }

            @if (tab === 'sessions') {
              <section class="surface-card detail-panel"><div class="section-head"><div><span class="section-kicker">APPRENONS ENSEMBLE</span><h2>Séances de révision</h2></div><button class="btn btn-primary btn-small" (click)="showSession = true">+ Organiser une séance</button></div>
                @for (item of sessions; track item.seance.id) {
                  <article class="session-card"><div class="session-calendar"><b>{{day(item.seance.debut)}}</b><span>{{month(item.seance.debut)}}</span></div><div class="session-card-body">
                    <div class="session-title-row"><h3>{{item.seance.titre}}</h3><span class="pill" [class.pill-warn]="item.seance.statut === 'PENDING_ROOM'">{{statusName(item.seance.statut)}}</span></div>
                    <p>{{item.seance.description}}</p><div class="session-meta"><span>◷ {{dateTime(item.seance.debut)}}</span><span>⌖ {{modeName(item.seance.mode)}}</span><span>◌ {{item.inscrits}}/{{item.seance.capaciteMax}}</span></div>
                    @if (item.seance.mode !== 'PRESENTIEL' && item.seance.lienVisio && item.seance.statut === 'CONFIRMED') {<a [href]="item.seance.lienVisio" target="_blank" rel="noopener noreferrer" class="subtle-link">Lien de visioconférence ↗</a>}
                    <div class="session-actions">
                    @if (item.seance.statut === 'CONFIRMED') {
                      @if (item.maParticipation === 'INSCRIT') {<span class="membership-badge">✓ Inscrit(e)</span><button class="btn btn-small btn-outline" (click)="leaveSession(item.seance.id)">Se désinscrire</button>}
                      @else {<button class="btn btn-small btn-primary" (click)="joinSession(item.seance.id)">Participer ↗</button>}
                    }
                    @if (item.seance.organisateurId === api.actor() && item.seance.statut !== 'CANCELLED') {<button class="btn btn-small btn-ghost danger-text" (click)="cancelSession(item.seance.id)">Annuler la séance</button>}
                    </div>
                  </div></article>
                } @empty {<div class="empty-small"><div class="empty-small-icon">▤</div><b>Aucune séance organisée</b><p>Propose le premier rendez-vous de révision !</p><button class="btn btn-outline" (click)="showSession = true">Créer une séance</button></div>}
              </section>
            }

            @if (tab === 'members') {
              <section class="surface-card detail-panel"><div class="section-head"><div><span class="section-kicker">LA FORCE DU COLLECTIF</span><h2>Membres du groupe</h2></div></div>
                @for (member of members; track member.id) {
                  <div class="member-row"><div class="avatar avatar-teal">{{avatar(member.etudiantId)}}</div><div class="member-details"><b>{{member.etudiantId}}</b><span>{{member.role === 'PROPRIETAIRE' ? 'Propriétaire' : member.role === 'MODERATEUR' ? 'Modérateur' : 'Membre'}}</span></div>
                    @if (member.statut === 'EN_ATTENTE' && isModerator) {<div class="member-decisions"><button class="btn btn-small btn-primary" (click)="decide(member.id,true)">Accepter</button><button class="btn btn-small btn-outline" (click)="decide(member.id,false)">Refuser</button></div>}
                    @else {<span class="pill" [class.pill-warn]="member.statut === 'EN_ATTENTE'">{{member.statut === 'ACTIVE' ? '✓ Actif' : member.statut === 'EN_ATTENTE' ? '◷ En attente' : member.statut}}</span>}
                    @if (member.statut === 'ACTIVE' && member.role !== 'PROPRIETAIRE' && isModerator) {
                      <div class="member-manage">
                        @if (group.monRole === 'PROPRIETAIRE') {
                          <button title="Changer son rôle" (click)="changeRole(member.id, member.role === 'MODERATEUR' ? 'MEMBRE' : 'MODERATEUR')">{{member.role === 'MODERATEUR' ? 'Rétrograder' : 'Promouvoir'}}</button>
                          <button title="Transférer la propriété" (click)="transfer(member.id)">Transférer</button>
                        }
                        <button class="danger-text" title="Exclure ce membre" (click)="remove(member.id)">Exclure</button>
                      </div>
                    }
                  </div>
                }
              </section>
            }
          </div>

          <aside class="detail-aside"><div class="surface-card about-card"><span class="section-kicker">À PROPOS</span><h3>Le groupe en bref</h3><div class="about-item"><span>◌</span><div><small>MEMBRES</small><b>{{item.membresActifs}} sur {{item.groupe.capaciteMax}} places</b></div></div><div class="about-item"><span>◉</span><div><small>VISIBILITÉ</small><b>{{item.groupe.visibilite === 'PUBLIC' ? 'Public' : 'Privé'}}</b></div></div><div class="about-item"><span>✦</span><div><small>MATIÈRE</small><b>{{subjectName(item.groupe.matiereId)}}</b></div></div><div class="about-item"><span>▤</span><div><small>CRÉATION</small><b>{{dateTime(item.groupe.creeLe)}}</b></div></div>
            @if (item.monRole === 'PROPRIETAIRE') {<button class="btn btn-outline btn-full" (click)="showEdit = true">Modifier les informations</button><button class="btn btn-ghost danger-text btn-full" (click)="archive()">Archiver le groupe</button>}
          </div><div class="aside-quote">✦ <em>« Seul on va vite, ensemble on va plus loin. »</em></div></aside>
        </div>
      } @else {
        <div class="private-preview surface-card"><div class="private-preview-icon">⌁</div><h2>{{item.monStatut === 'EN_ATTENTE' ? 'Ta demande a bien été envoyée' : 'Rejoins cette communauté'}}</h2><p>{{item.monStatut === 'EN_ATTENTE' ? 'Un responsable du groupe doit accepter ta demande avant que tu puisses participer.' : 'Accède aux messages et aux séances de ce groupe en le rejoignant.'}}</p></div>
      }
    }

    @if (showSession && group) {
      <div class="modal-backdrop" (click)="showSession = false"><section class="modal-card" role="dialog" aria-modal="true" aria-labelledby="session-modal-title" (click)="$event.stopPropagation()">
        <div class="modal-head"><div><span class="section-kicker">NOUVEAU RENDEZ-VOUS</span><h2 id="session-modal-title">Organiser une séance</h2></div><button class="icon-button" (click)="showSession = false" aria-label="Fermer">×</button></div>
        <div class="form-fields"><label>Titre <span>*</span><input [(ngModel)]="draftSession.titre" maxlength="160" placeholder="Ex. Révisions des API REST"></label>
          <label>Description<textarea [(ngModel)]="draftSession.description" rows="2" placeholder="Quel est le programme ?"></textarea></label>
          <div class="form-row"><label>Début <span>*</span><input type="datetime-local" [(ngModel)]="draftSession.debut"></label><label>Fin <span>*</span><input type="datetime-local" [(ngModel)]="draftSession.fin"></label></div>
          <div class="form-row"><label>Mode <span>*</span><select [(ngModel)]="draftSession.mode"><option value="EN_LIGNE">En ligne</option><option value="PRESENTIEL">Présentiel</option><option value="HYBRIDE">Hybride</option></select></label><label>Places disponibles <span>*</span><input type="number" min="1" [max]="group.groupe.capaciteMax" [(ngModel)]="draftSession.capaciteMax"></label></div>
          @if (draftSession.mode !== 'PRESENTIEL') {<label>Lien de visioconférence <span>*</span><input [(ngModel)]="draftSession.lienVisio" placeholder="https://meet.google.com/..."></label>}
          @if (draftSession.mode !== 'EN_LIGNE') {<label>Identifiant de la salle <span>*</span><input type="number" min="1" [(ngModel)]="draftSession.espaceId"><small class="field-help">Le lien avec Room Reservation n'est pas encore confirmé : la séance restera en attente de salle.</small></label>}
        </div>
        @if (formError) {<div class="alert alert-error">{{formError}}</div>}
        <div class="modal-actions"><button class="btn btn-ghost" (click)="showSession = false">Annuler</button><button class="btn btn-primary" (click)="createSession()" [disabled]="busy">Créer la séance ↗</button></div>
      </section></div>
    }

    @if (showEdit && group) {
      <div class="modal-backdrop" (click)="showEdit = false"><section class="modal-card" role="dialog" aria-modal="true" aria-labelledby="edit-title" (click)="$event.stopPropagation()">
        <div class="modal-head"><h2 id="edit-title">Modifier le groupe</h2><button class="icon-button" (click)="showEdit = false" aria-label="Fermer">×</button></div>
        <div class="form-fields"><label>Nom<input [(ngModel)]="editGroup.nom"></label><label>Description<textarea [(ngModel)]="editGroup.description" rows="3"></textarea></label><div class="form-row"><label>Capacité<input type="number" min="2" [(ngModel)]="editGroup.capaciteMax"></label><label>Visibilité<select [(ngModel)]="editGroup.visibilite"><option value="PUBLIC">Public</option><option value="PRIVE">Privé</option></select></label></div></div>
        @if (formError) {<div class="alert alert-error">{{formError}}</div>}
        <div class="modal-actions"><button class="btn btn-ghost" (click)="showEdit = false">Annuler</button><button class="btn btn-primary" (click)="saveGroup()">Enregistrer</button></div>
      </section></div>
    }
  `
})
export class GroupPage implements OnInit {
  api = inject(CommunityApi);
  route = inject(ActivatedRoute);
  router = inject(Router);
  groupId = 0;
  group: GroupView | null = null;
  subjects: Subject[] = [];
  members: Membership[] = [];
  messages: GroupMessage[] = [];
  sessions: SessionView[] = [];
  tab: 'chat' | 'sessions' | 'members' = 'chat';
  loading = true;
  busy = false;
  error = '';
  notice = '';
  formError = '';
  newMessage = '';
  editingMessage: number | null = null;
  editContent = '';
  showSession = false;
  showEdit = false;
  editGroup: { nom: string; description: string; capaciteMax: number; visibilite: Visibility } =
    { nom: '', description: '', capaciteMax: 12, visibilite: 'PUBLIC' };
  draftSession: SessionCreate = {
    groupeId: 0, titre: '', description: '', debut: '', fin: '', mode: 'EN_LIGNE',
    espaceId: null, lienVisio: 'https://meet.google.com/', capaciteMax: 10
  };

  get isMember() { return this.group?.monStatut === 'ACTIVE'; }
  get isModerator() { return this.group?.monRole === 'PROPRIETAIRE' || this.group?.monRole === 'MODERATEUR'; }
  ngOnInit() { this.route.paramMap.subscribe(p => { this.groupId = Number(p.get('id')); this.load(); }); }

  async load() {
    this.loading = true; this.error = '';
    try {
      [this.group, this.subjects] = await Promise.all([firstValueFrom(this.api.group(this.groupId)), firstValueFrom(this.api.subjects())]);
      if (this.isMember) {
        [this.members, this.messages, this.sessions] = await Promise.all([
          firstValueFrom(this.api.members(this.groupId)),
          firstValueFrom(this.api.messages(this.groupId)),
          firstValueFrom(this.api.sessions(this.groupId))
        ]);
      } else { this.members = []; this.messages = []; this.sessions = []; }
      this.draftSession.groupeId = this.groupId;
      if (this.group) {
        this.draftSession.capaciteMax = Math.min(10, this.group.groupe.capaciteMax);
        this.editGroup = { nom: this.group.groupe.nom, description: this.group.groupe.description,
          capaciteMax: this.group.groupe.capaciteMax, visibilite: this.group.groupe.visibilite };
      }
    } catch (e) { this.error = errorText(e); }
    finally { this.loading = false; }
  }
  private async action(task: () => Promise<unknown>, success: string) {
    this.error = ''; this.notice = ''; this.busy = true;
    try { await task(); this.notice = success; await this.load(); }
    catch (e) { this.error = errorText(e); }
    finally { this.busy = false; }
  }
  join() { this.action(() => firstValueFrom(this.api.joinGroup(this.groupId)), 'Ta demande a été prise en compte.'); }
  leave() { if (confirm('Quitter ce groupe ?')) this.action(() => firstValueFrom(this.api.leaveGroup(this.groupId)), 'Tu as quitté le groupe.'); }
  archive() { if (confirm('Archiver définitivement ce groupe ?')) this.action(() => firstValueFrom(this.api.archiveGroup(this.groupId)), 'Le groupe est archivé.'); }
  sendMessage() {
    if (!this.newMessage.trim() || this.busy) return;
    const text = this.newMessage;
    this.action(() => firstValueFrom(this.api.sendMessage(this.groupId, text)), 'Message envoyé.');
    this.newMessage = '';
  }
  saveMessage(id: number) {
    if (!this.editContent.trim()) return;
    this.action(() => firstValueFrom(this.api.updateMessage(id, this.editContent)), 'Message modifié.');
    this.editingMessage = null;
  }
  deleteMessage(id: number) { if (confirm('Supprimer ce message ?')) this.action(() => firstValueFrom(this.api.deleteMessage(id)), 'Message supprimé.'); }
  decide(id: number, accept: boolean) { this.action(() => firstValueFrom(this.api.decideMember(this.groupId, id, accept)), accept ? 'Demande acceptée.' : 'Demande refusée.'); }
  changeRole(id: number, role: 'MEMBRE' | 'MODERATEUR') { this.action(() => firstValueFrom(this.api.changeRole(this.groupId, id, role)), 'Rôle modifié.'); }
  transfer(id: number) { if (confirm('Transférer la propriété de ce groupe ?')) this.action(() => firstValueFrom(this.api.transferGroup(this.groupId, id)), 'Propriété transférée.'); }
  remove(id: number) { if (confirm('Exclure ce membre ?')) this.action(() => firstValueFrom(this.api.removeMember(this.groupId, id)), 'Membre exclu.'); }
  joinSession(id: number) { this.action(() => firstValueFrom(this.api.joinSession(id)), 'Inscription confirmée.'); }
  leaveSession(id: number) { this.action(() => firstValueFrom(this.api.leaveSession(id)), 'Inscription annulée.'); }
  cancelSession(id: number) { if (confirm('Annuler cette séance ?')) this.action(() => firstValueFrom(this.api.cancelSession(id)), 'Séance annulée.'); }

  async createSession() {
    this.formError = '';
    if (!this.draftSession.titre.trim() || !this.draftSession.debut || !this.draftSession.fin ||
        this.draftSession.fin <= this.draftSession.debut || this.draftSession.capaciteMax < 1 ||
        (this.draftSession.mode !== 'PRESENTIEL' && !this.draftSession.lienVisio?.trim()) ||
        (this.draftSession.mode !== 'EN_LIGNE' && !this.draftSession.espaceId)) {
      this.formError = 'Vérifie les dates, le titre, les places et les informations du mode choisi.'; return;
    }
    this.busy = true;
    try {
      await firstValueFrom(this.api.createSession(this.draftSession));
      this.showSession = false; this.tab = 'sessions'; this.notice = 'Séance créée !'; await this.load();
    } catch (e) { this.formError = errorText(e); }
    finally { this.busy = false; }
  }

  async saveGroup() {
    this.formError = '';
    try { await firstValueFrom(this.api.updateGroup(this.groupId, this.editGroup)); this.showEdit = false; this.notice = 'Groupe modifié.'; await this.load(); }
    catch (e) { this.formError = errorText(e); }
  }

  subjectName(id: number) { return this.subjects.find(s => s.id === id)?.nom || 'Matière'; }
  avatar(name: string) { return name.split(/[. _-]+/).slice(0, 2).map(v => v[0]?.toUpperCase() || '').join(''); }
  day(date: string) { return new Date(date).toLocaleDateString('fr-FR', { day: '2-digit' }); }
  month(date: string) { return new Date(date).toLocaleDateString('fr-FR', { month: 'short' }); }
  dateTime(date: string) { return new Date(date).toLocaleString('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' }); }
  modeName(mode: Mode) { return ({ EN_LIGNE: 'En ligne', PRESENTIEL: 'Sur campus', HYBRIDE: 'Hybride' })[mode]; }
  statusName(status: string) { return ({ PENDING_ROOM: 'Salle en attente', CONFIRMED: 'Confirmée', REJECTED: 'Refusée', CANCELLED: 'Annulée', COMPLETED: 'Terminée' } as Record<string, string>)[status] || status; }
}
