import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { LostFoundApi } from './lost-found.api';
import { Annonce, MessageAnnonce } from './lost-found.models';
import { Ui } from '../../core/ui';

@Component({
  selector: 'app-lf-messages',
  styleUrl: './lost-found.scss',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="lf-module">
      <a class="retour" [routerLink]="['/app/objets-perdus', annonceId]">← Retour à l'annonce</a>
      @if (annonce(); as a) {
        <header class="lf-chat-title">
          <div><h1>Messages de l'annonce</h1><p><b>{{ a.titre }}</b> · {{ a.lieu }}</p></div>
          <span class="lf-status" [class.done]="a.statut === 'RECUPERE'">{{ statut(a.statut) }}</span>
        </header>
      }
      <section class="lf-chat-card">
        <div class="lf-chat-list">
          @for (m of messages(); track m.idMessage) {
            <article class="lf-chat-message">
              <div class="lf-chat-avatar">{{ initiales(m.nomExpediteur) }}</div>
              <div class="lf-chat-bubble">
                <div class="lf-chat-meta"><b>{{ m.nomExpediteur }}</b><small>{{ date(m.dateEnvoi) }}</small></div>
                @if (editionId() === m.idMessage) {
                  <textarea [(ngModel)]="texteEdition" rows="2"></textarea>
                  <div class="lf-chat-actions"><button class="lf-btn lf-primary" (click)="enregistrerEdition(m)">Enregistrer</button><button class="lf-btn lf-outline" (click)="editionId.set(null)">Annuler</button></div>
                } @else {
                  <p>{{ m.contenu }}</p>
                  <div class="lf-chat-actions">
                    <button class="lf-text-action" (click)="commencerEdition(m)">Modifier</button>
                    <button class="lf-text-action danger" (click)="supprimer(m)">Supprimer</button>
                  </div>
                }
              </div>
            </article>
          } @empty { <div class="vide">Aucun message pour cette annonce. Soyez le premier à écrire.</div> }
        </div>

        @if (annonce()?.statut === 'RECUPERE') {
          <div class="lf-notice">L'ajout de message n'est plus possible car l'annonce est marquée comme récupérée.</div>
        } @else {
          <form class="lf-chat-compose" (ngSubmit)="envoyer()">
            <input name="contenu" [(ngModel)]="nouveauMessage" placeholder="Écrire un message…" maxlength="2000" autocomplete="off">
            <button class="lf-btn lf-primary" type="submit" [disabled]="!nouveauMessage.trim() || envoi()">➤</button>
          </form>
        }
      </section>
    </div>
  `
})
export class MessagesPage implements OnInit {
  private route = inject(ActivatedRoute);
  private api = inject(LostFoundApi);
  private ui = inject(Ui);

  annonceId = Number(this.route.snapshot.paramMap.get('id'));
  annonce = signal<Annonce | null>(null);
  messages = signal<MessageAnnonce[]>([]);
  nouveauMessage = '';
  editionId = signal<number | null>(null);
  texteEdition = '';
  envoi = signal(false);

  ngOnInit() {
    this.api.annonce(this.annonceId).subscribe({ next: a => this.annonce.set(a), error: () => {} });
    this.chargerMessages();
  }
  chargerMessages() {
    this.api.messagesParAnnonce(this.annonceId).subscribe({ next: m => this.messages.set(m ?? []), error: () => {} });
  }
  envoyer() {
    let idExpediteur: number;
    try { idExpediteur = this.api.idUtilisateurConnecte(); }
    catch (e) { this.ui.toast((e as Error).message, 'ko'); return; }
    const contenu = this.nouveauMessage.trim();
    if (!contenu) return;
    this.envoi.set(true);
    this.api.ajouterMessage(this.annonceId, contenu, idExpediteur).subscribe({
      next: () => { this.nouveauMessage = ''; this.envoi.set(false); this.chargerMessages(); },
      error: () => this.envoi.set(false)
    });
  }
  commencerEdition(m: MessageAnnonce) { this.editionId.set(m.idMessage); this.texteEdition = m.contenu; }
  enregistrerEdition(m: MessageAnnonce) {
    const texte = this.texteEdition.trim(); if (!texte) return;
    this.api.modifierMessage(m.idMessage, texte).subscribe({
      next: () => { this.editionId.set(null); this.ui.toast('Message modifié'); this.chargerMessages(); }, error: () => {}
    });
  }
  async supprimer(m: MessageAnnonce) {
    if (!(await this.ui.confirmer('Supprimer ce message ?', 'Supprimer'))) return;
    this.api.supprimerMessage(m.idMessage).subscribe({ next: () => { this.ui.toast('Message supprimé'); this.chargerMessages(); }, error: () => {} });
  }
  initiales(nom: string) { return (nom || '?').split(' ').map(x => x[0]).slice(0, 2).join('').toUpperCase(); }
  date(v: string) { return v ? new Date(v).toLocaleString('fr-FR', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }) : ''; }
  statut(v: string) { return ({ NON_RECUPERE: 'NON RÉCUPÉRÉ', EN_COURS: 'EN COURS', RECUPERE: 'RÉCUPÉRÉ' } as Record<string, string>)[v] ?? v; }
}
